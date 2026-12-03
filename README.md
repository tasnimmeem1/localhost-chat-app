# Local Chat

A JavaFX networking workspace that preserves the three tools from the original project: **Port Test**, **Client / Server**, and **Live Chat**. The TCP server binds only to `127.0.0.1:6666`; it does not listen on the network.

## Requirements

- JDK 21
- Maven (or the included Maven wrapper)

## Run

On Windows:

```powershell
.\mvnw.cmd clean javafx:run
```

On macOS or Linux:

```bash
./mvnw clean javafx:run
```

The app opens on **Live Chat**. Use the three tabs to switch between the original project options:

- **Port Test** checks whether a localhost TCP port accepts a connection. The original common port choices are included, along with `6666` for this app.
- **Client / Server** has separate **Server page** and **Client page** views. Send a message from the client page and see it arrive in the server activity log.
- **Live Chat** shows Alex and Jordan as two clients. Send from either panel; the server broadcasts the message to both.

## How it works

- `LocalChatServer` binds the TCP server to `127.0.0.1` and broadcasts each received message to connected clients.
- `ChatConnection` gives each participant its own TCP socket and reads messages on a virtual thread.
- `MainController` updates the JavaFX interface on the JavaFX application thread.
- The port tester accepts only `localhost` or a loopback IP address, so it remains local.
- `main_form.fxml` defines the three workspaces; `chat.css` provides their styling.

The server uses port `6666`. Close another process using that port before starting the application if the port is unavailable.

## One-minute demo outline

1. Show the three original options: Port Test, Client / Server, and Live Chat.
2. In **Client / Server**, open the Server page, then the Client page and send a short message. Show it in the server activity log.
3. Open **Live Chat**. In Alex's panel send: `Hi Jordan, can you see this?`
4. Show the message appearing in both panels, then reply from Jordan.
5. Point out the `127.0.0.1:6666` address and that connections stay on localhost.
