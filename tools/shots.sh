cd /home/claude/rasy; LIBGL_ALWAYS_SOFTWARE=1 timeout 560 xvfb-run -a -s "-screen 0 1280x720x24" gradle runClient -PneoJar=/home/claude/src/neotest248/build/libs/neoorigins-test-2.2.48.jar > /tmp/cl.log 2>&1
grep -E "error:|\[SHOT\]|\[ESC\]|\[STEP\]|Unreported|Exception in|at ua.rasy|Caused" /tmp/cl.log | cut -c1-200 | tail -60; ls run/screenshots
