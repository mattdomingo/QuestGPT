echo "Stopping QuestGPT [DEMO]"
# Kill frontend on port 3000
lsof -ti:3000 | xargs kill 2>/dev/null
# Kill backend on port 8080
lsof -ti:8080 | xargs kill 2>/dev/null

echo "Done"