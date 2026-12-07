FROM python:3.12-slim
WORKDIR /app
RUN groupadd -g 10001 app && useradd -u 10001 -g app app && mkdir /data && chown app:app /data
COPY service.py .
USER 10001:10001
ENV PYTHONDONTWRITEBYTECODE=1
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=3s --start-period=5s CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8080/health/ready', timeout=2).close()"]
CMD ["python", "service.py", "--host", "0.0.0.0", "--db", "/data/inventory.db"]
