@echo off
echo Starting iTech Backend with DEV profile...
echo.
set SPRING_PROFILES_ACTIVE=dev
java -jar target/itech-backend-1.0.0.jar
pause