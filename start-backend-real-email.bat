@echo off
echo Starting backend with REAL EMAIL sending enabled...
echo ========================================
echo Profile: dev
echo Email Simulation: DISABLED (Real emails will be sent)
echo ========================================

"C:\Program Files\Java\jdk-21\bin\java.exe" ^
    -Dspring.profiles.active=dev ^
    -Demail.simulation.enabled=false ^
    -jar "C:\Users\Dipanshu pandey\OneDrive\Desktop\main backend\target\itech-backend.jar"

pause