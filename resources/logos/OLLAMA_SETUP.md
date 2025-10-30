# Ollama Usage Guide

This document explains how to use the shared **Ollama container** running on VM.  
It covers starting/stopping the container, pulling new models, and safely running inference.

---

## Overview

- **Container name:** `ollama`
- **Port:** `11434`
- **Docker volume:** `ollama-data` (stores all downloaded models)
- **Ollama API endpoint:** `http://128.105.37.209:11434`
  - **128.105.37.209** is our VM ip, this is how we prompt a model without running an interactive session

The Ollama container runs a single shared model server that everyone can access.  

**Do not use** `docker exec -it ollama ollama run ...` — it interferes with the running service because it creates a single-user interactive session. 
Instead, use `curl http://128.105.37.209:11434/api/generate -d '{ "model": "<model_name>", "prompt": "<prompt>" }'` (remove the <> in model_name and prompt)

---

## Starting and Stopping the Container

### Start the container
```bash
docker start ollama
```

### Stop the container
```bash
docker stop ollama
```

### Check if it’s running
```bash
docker ps
```
You should see:
```
CONTAINER ID   IMAGE            COMMAND              PORTS                    NAMES
xxxxxx          ollama/ollama    "/bin/ollama serve"  0.0.0.0:11434->11434/tcp   ollama
```

---

## Recreating the Container (if necessary)

If the container stops working:

```bash
docker rm -f ollama
docker run -d   -p 11434:11434   -v ollama-data:/root/.ollama   --name ollama   ollama/ollama
```

This will create a new Ollama container and reattach the same persistent model volume.

---

## Pulling Models

To download a new model inside the container:

```bash
docker exec -it ollama ollama pull <model_name>
```

All models are stored in the shared Docker volume (`ollama-data`), so they don’t need to be re-downloaded.
Do not pull a model with over 7B parameters, it will significantly increase utilized storage on our VM and will not run due to RAM capacities on the VM (15GB)

---

## Using the Model (for All Users)

### Use `curl`
```bash
curl http://128.105.37.209:11434/api/generate   -d '{ "model": "<model_name>", "prompt": "Hello there!" }'
```

This returns a JSON stream containing the model’s responses.

---

## Multi-User Access

Ollama runs a background API server inside the container.  
This means multiple users can safely connect **simultaneously** over port `11434`.

**Do not** open interactive sessions inside the container (e.g. `docker exec -it ollama ollama run <model_name>` from inside).  
Those are single-user operations and can disrupt the running daemon.
We should handle requests using the curl command as the ollama API is designed to handle multiple requests simultaneously. 

---

## Useful Commands

| Purpose | Command |
|----------|----------|
| List models | `docker exec -it ollama ollama list` |
| Show version | `docker exec -it ollama ollama --version` |
| View logs | `docker logs -f ollama` |
| Remove a model | `docker exec -it ollama ollama rm <model_name>` |
| Check disk usage | `docker system df` |

---

## Notes

- All models are shared between users.
- The `ollama-data` volume persists across restarts and container rebuilds.

---

## Reference Summary

| Task | Command |
|------|----------|
| Start Ollama Container | `docker start ollama` |
| Stop Ollama Container | `docker stop ollama` |
| Pull model | `docker exec -it ollama ollama pull <model_name>` |
| List models | `docker exec -it ollama ollama list` |
| Run a prompt | `curl http://128.105.37.209:11434/api/generate -d '{ "model": "<model_name>", "prompt": "Hi!" }'` |
