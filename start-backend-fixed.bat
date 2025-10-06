@echo off
echo ========================================
echo Starting backend with REAL EMAIL sending enabled...
echo JWT Secret Key: FIXED (256-bit secure)
echo ========================================
echo Profile: dev
echo Email Simulation: DISABLED (Real emails will be sent)
echo ========================================
java "-Dspring.profiles.active=dev" "-Demail.simulation.enabled=false" -jar target/itech-backend.jar
pause