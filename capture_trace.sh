#!/bin/bash

# Query-in-Loop Trace Capture Script
# Automates Perfetto trace recording for query pattern analysis

set -e

PACKAGE_NAME="com.example.queryinlooptest"
TRACE_DIR="traces"
TIMESTAMP=$(date +%Y%m%d_%H%M%S)
TRACE_FILE="${TRACE_DIR}/trace_${TIMESTAMP}.perfetto"
DURATION=30

# Colors
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${GREEN}╔═══════════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}║   Query-in-Loop Perfetto Trace Capture Tool      ║${NC}"
echo -e "${GREEN}╚═══════════════════════════════════════════════════╝${NC}"
echo ""

# Check if adb is available
if ! command -v adb &> /dev/null; then
    echo -e "${RED}❌ Error: adb not found. Please install Android SDK Platform Tools.${NC}"
    exit 1
fi

# Check if device is connected
if ! adb devices | grep -q "device$"; then
    echo -e "${RED}❌ Error: No Android device connected.${NC}"
    echo "Please connect a device and enable USB debugging."
    exit 1
fi

echo -e "${GREEN}✅ Device connected${NC}"

# Create traces directory
mkdir -p "${TRACE_DIR}"

# Function to start perfetto recording
start_recording() {
    echo ""
    echo -e "${YELLOW}🎬 Starting Perfetto recording...${NC}"
    echo "Duration: ${DURATION} seconds"
    echo "Output: ${TRACE_FILE}"
    echo ""
    
    # Create perfetto config
    cat > /tmp/perfetto_config.txt << 'EOF'
buffers: {
    size_kb: 63488
    fill_policy: DISCARD
}

buffers: {
    size_kb: 2048
    fill_policy: DISCARD
}

data_sources: {
    config {
        name: "linux.ftrace"
        ftrace_config {
            ftrace_events: "sched/sched_switch"
            ftrace_events: "power/suspend_resume"
            ftrace_events: "sched/sched_wakeup"
            ftrace_events: "sched/sched_wakeup_new"
            ftrace_events: "sched/sched_waking"
            ftrace_events: "sched/sched_process_exit"
            ftrace_events: "sched/sched_process_free"
            ftrace_events: "task/task_newtask"
            ftrace_events: "task/task_rename"
            atrace_categories: "dalvik"
            atrace_categories: "database"
            atrace_categories: "view"
            atrace_categories: "sched"
            atrace_categories: "freq"
            atrace_categories: "idle"
            atrace_apps: "com.example.queryinlooptest"
        }
    }
}

data_sources: {
    config {
        name: "linux.process_stats"
        target_buffer: 1
        process_stats_config {
            scan_all_processes_on_start: true
        }
    }
}

duration_ms: 30000
EOF

    # Start perfetto in background
    adb shell "perfetto -c - --txt -o /data/misc/perfetto-traces/trace" < /tmp/perfetto_config.txt &
    PERFETTO_PID=$!
    
    echo -e "${GREEN}✅ Recording started (PID: $PERFETTO_PID)${NC}"
    echo ""
    echo -e "${YELLOW}⏱️  You have ${DURATION} seconds to run test cases in the app${NC}"
    echo ""
    echo "Recommended test sequence:"
    echo "  1. Seed Database"
    echo "  2. Basic Query in Loop (BAD)"
    echo "  3. Batch Query (GOOD)"
    echo "  4. Nested Query in Loop (BAD)"
    echo "  5. JOIN Query (GOOD)"
    echo "  6. Complex Query in Loop (BAD)"
    echo ""
    
    # Countdown
    for i in $(seq $DURATION -5 1); do
        echo -ne "\rTime remaining: ${i}s "
        sleep 5
    done
    echo ""
    
    # Wait for perfetto to finish
    wait $PERFETTO_PID
    
    echo -e "${GREEN}✅ Recording completed${NC}"
}

# Function to pull trace
pull_trace() {
    echo ""
    echo -e "${YELLOW}📥 Pulling trace file...${NC}"
    
    if adb pull /data/misc/perfetto-traces/trace "${TRACE_FILE}"; then
        echo -e "${GREEN}✅ Trace saved to: ${TRACE_FILE}${NC}"
        
        # Get file size
        SIZE=$(du -h "${TRACE_FILE}" | cut -f1)
        echo "File size: ${SIZE}"
        
        # Clean up device
        adb shell rm /data/misc/perfetto-traces/trace
    else
        echo -e "${RED}❌ Error pulling trace file${NC}"
        echo "Try running with root: adb root && adb pull ..."
        exit 1
    fi
}

# Function to analyze trace (basic)
analyze_trace() {
    echo ""
    echo -e "${YELLOW}📊 Basic Analysis...${NC}"
    echo ""
    
    # Check if trace_processor is available
    if command -v trace_processor &> /dev/null; then
        echo "Running SQL queries..."
        
        # Count queries
        QUERY_COUNT=$(trace_processor "${TRACE_FILE}" \
            "SELECT COUNT(*) FROM slice WHERE name LIKE '%Query_User_%'" \
            2>/dev/null | tail -1)
        
        echo "Total Query slices: ${QUERY_COUNT}"
        
        # Get test durations
        trace_processor "${TRACE_FILE}" \
            "SELECT name, dur/1e6 as duration_ms FROM slice WHERE name LIKE '%BAD%' OR name LIKE '%GOOD%' ORDER BY ts" \
            2>/dev/null | column -t
    else
        echo "trace_processor not found. Install Perfetto tools for detailed analysis."
        echo "Download from: https://perfetto.dev/docs/quickstart/trace-analysis"
    fi
}

# Function to open in Perfetto UI
open_ui() {
    echo ""
    echo -e "${YELLOW}🌐 Opening Perfetto UI...${NC}"
    
    # Try to open browser
    if command -v xdg-open &> /dev/null; then
        xdg-open "https://ui.perfetto.dev"
    elif command -v open &> /dev/null; then
        open "https://ui.perfetto.dev"
    else
        echo "Please open https://ui.perfetto.dev manually"
    fi
    
    echo ""
    echo "Drag and drop this file into Perfetto UI:"
    echo "  ${TRACE_FILE}"
}

# Main menu
main_menu() {
    echo ""
    echo "What would you like to do?"
    echo "  1) Record new trace"
    echo "  2) Analyze existing trace"
    echo "  3) Open Perfetto UI"
    echo "  4) Quick capture (record + analyze)"
    echo "  5) Exit"
    echo ""
    read -p "Choice [1-5]: " choice
    
    case $choice in
        1)
            start_recording
            pull_trace
            analyze_trace
            open_ui
            ;;
        2)
            read -p "Enter trace file path: " trace_path
            TRACE_FILE="${trace_path}"
            analyze_trace
            ;;
        3)
            open_ui
            ;;
        4)
            start_recording
            pull_trace
            analyze_trace
            open_ui
            ;;
        5)
            echo "Goodbye!"
            exit 0
            ;;
        *)
            echo -e "${RED}Invalid choice${NC}"
            main_menu
            ;;
    esac
}

# Check if app is installed
check_app() {
    if ! adb shell pm list packages | grep -q "${PACKAGE_NAME}"; then
        echo -e "${RED}❌ App not installed: ${PACKAGE_NAME}${NC}"
        echo ""
        read -p "Would you like to install it now? (y/n): " install_choice
        if [ "$install_choice" = "y" ]; then
            if [ -f "app/build/outputs/apk/debug/app-debug.apk" ]; then
                echo "Installing app..."
                adb install -r app/build/outputs/apk/debug/app-debug.apk
                echo -e "${GREEN}✅ App installed${NC}"
            else
                echo -e "${RED}❌ APK not found. Please build the app first:${NC}"
                echo "  ./gradlew assembleDebug"
                exit 1
            fi
        else
            exit 1
        fi
    else
        echo -e "${GREEN}✅ App installed${NC}"
    fi
}

# Launch app
launch_app() {
    echo ""
    read -p "Would you like to launch the app now? (y/n): " launch_choice
    if [ "$launch_choice" = "y" ]; then
        echo "Launching app..."
        adb shell am start -n "${PACKAGE_NAME}/.MainActivity"
        sleep 2
        echo -e "${GREEN}✅ App launched${NC}"
    fi
}

# Parse arguments
while getopts "d:h" opt; do
    case $opt in
        d)
            DURATION=$OPTARG
            ;;
        h)
            echo "Usage: $0 [-d duration_seconds] [-h]"
            echo ""
            echo "Options:"
            echo "  -d SECONDS    Recording duration (default: 30)"
            echo "  -h            Show this help"
            exit 0
            ;;
        \?)
            echo "Invalid option: -$OPTARG" >&2
            exit 1
            ;;
    esac
done

# Run main flow
check_app
launch_app
main_menu

echo ""
echo -e "${GREEN}╔═══════════════════════════════════════════════════╗${NC}"
echo -e "${GREEN}║              Analysis Complete!                    ║${NC}"
echo -e "${GREEN}╚═══════════════════════════════════════════════════╝${NC}"
echo ""
echo "Trace files saved in: ${TRACE_DIR}/"
echo ""
echo "Next steps:"
echo "  1. Open https://ui.perfetto.dev"
echo "  2. Load trace: ${TRACE_FILE}"
echo "  3. Use SQL queries from ANALYSIS_GUIDE.md"
echo "  4. Look for Query_User_* patterns"
echo ""
