#!/usr/bin/env python3
"""Servidor 'burro' para receber as mensagens do app Android.

O app abre uma conexao TCP NOVA por mensagem, entao este servidor
fica num loop aceitando conexoes indefinidamente.

Uso no PC:
    adb reverse tcp:8080 tcp:8080   # faca o reverse antes
    python3 server_pc.py            # deixe rodando
"""
import socket

HOST = "0.0.0.0"
PORT = 8080

def main():
    with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as srv:
        srv.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
        srv.bind((HOST, PORT))
        srv.listen(5)
        print(f"Escutando em {HOST}:{PORT} ... (Ctrl+C para sair)")
        while True:
            conn, addr = srv.accept()
            with conn:
                data = bytearray()
                while True:
                    chunk = conn.recv(4096)
                    if not chunk:
                        break
                    data.extend(chunk)
                msg = data.decode("utf-8", errors="replace").rstrip("\n")
                print(f"[{addr[0]}:{addr[1]}] {msg}")

if __name__ == "__main__":
    try:
        main()
    except KeyboardInterrupt:
        print("\nEncerrado.")
