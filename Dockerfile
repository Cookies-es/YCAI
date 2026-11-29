FROM python:3.11-slim
WORKDIR /app
COPY requirements-server.txt requirements-server.txt
RUN pip install --no-cache-dir -r requirements-server.txt
COPY ycai ycai
COPY api api
COPY checkpoints checkpoints
ENV YCAI_CHECKPOINT=/app/checkpoints/ycai-instruct.pt
EXPOSE 8000
CMD ["uvicorn", "api.server:app", "--host", "0.0.0.0", "--port", "8000"]
