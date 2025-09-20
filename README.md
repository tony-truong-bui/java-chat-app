# Java GUI Chat Server

A simple Java-based chat application with both graphical and command-line interfaces for client-server communication.

## Project Overview

This application provides a simple chat system with server and client components, allowing clients to connect to a central server and exchange messages. The application supports both graphical user interface (GUI) and command-line interface options.

## Features

- Real-time messaging between multiple clients
- GUI interface for both server and client components
- Command-line alternatives for both server and client
- Simple network communication over TCP/IP
- Local network support
- User-friendly message input and display

## Project Structure

```
src/GUIChatServer/
    ChatListener.java   // Handles client connections and message routing
    ChatServer.java     // Command-line server implementation
    Client.java         // Command-line client implementation
    GUIClient.java      // Graphical user interface for client
    GUIServer.java      // Graphical user interface for server
```

## Requirements

- Java Development Kit (JDK) 17 or compatible version
- Network connectivity between server and client machines

## How to Compile

From the project root directory:

```bash
# Create the build directory if it doesn't exist
mkdir -p build/classes

# Compile all Java files
javac -d build/classes src/GUIChatServer/*.java
```

## How to Run

### Starting the Server

You can run either the GUI server or command-line server:

#### GUI Server
```bash
java -cp build/classes GUIChatServer.GUIServer
```

#### Command-line Server
```bash
java -cp build/classes GUIChatServer.ChatServer
```

### Starting the Client

After the server is running, you can start one or more clients:

#### GUI Client
```bash
java -cp build/classes GUIChatServer.GUIClient
```

#### Command-line Client
```bash
java -cp build/classes GUIChatServer.Client
```

## Usage Instructions

1. Start the server first (either GUI or command-line version)
2. Start one or more client applications
3. For command-line clients:
   - Type your message and press Enter to send
   - Messages from other clients will display automatically
4. For GUI clients:
   - Enter your message in the text field
   - Click the "Send" button or press Enter to send
   - Received messages will display in the chat area

## Network Configuration

By default, the application uses:
- IP Address: 127.0.0.1
- Port: 12345

To use the application over a network, modify the IP address in the client code to match the server's IP address.

## Troubleshooting

- **Connection issues**: Make sure the server is running before starting clients
- **Java version errors**: Ensure all files are compiled with the same Java version
- **Port conflicts**: If port 12345 is in use, modify the port number in both server and client code

## Notes

This project is created for educational purposes.

## Author

[Truong Bui Quoc]
