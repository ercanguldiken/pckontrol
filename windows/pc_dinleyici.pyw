import os
import socket

PIN = "1234"
PORT = 9999

sock = socket.socket(socket.AF_INET, socket.SOCK_DGRAM)
sock.bind(("0.0.0.0", PORT))

while True:
    data, addr = sock.recvfrom(1024)
    msg = data.decode("utf-8", errors="ignore").strip()
    if msg == "PING":
        sock.sendto(b"PONG", addr)
    elif msg == f"SHUTDOWN:{PIN}":
        os.system("shutdown /s /t 5")
