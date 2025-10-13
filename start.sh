echo "Starting backend..."
cd backend
./gradlew bootRun > ../backend.log 2>&1 &
BACKEND_PID=$!

sleep 5
echo "Starting frontend..."
cd ../frontend
npm start

kill $BACKEND_PID 2>/dev/null