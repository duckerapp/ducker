(() => {
    const NativeWebSocket = window.WebSocket;
    const streams = new Set();
    const paths = new Set(["/traffic", "/memory", "/connections", "/connections/", "/logs"]);
    let frame = null;
    let started = DuckerDashboardLifecycle.isStarted();

    function transport() {
        if (!frame) {
            frame = document.createElement("iframe");
            frame.hidden = true;
            (document.body || document.documentElement).appendChild(frame);
        }
        return frame.contentWindow.WebSocket;
    }

    // Keep the page's subscription objects alive across a pause. The sockets belong to a separate
    // document so removing it tears down the transport even if the server never reads close frames.
    class DashboardStream extends EventTarget {
        constructor(url, protocols) {
            super();
            this.url = url;
            this.protocols = protocols;
            this.socket = null;
            this.readyState = NativeWebSocket.CONNECTING;
            this.protocol = "";
            this.extensions = "";
            this.binaryType = "blob";
            streams.add(this);
            if (started) this.connect();
            else Promise.resolve().then(() => this.park());
        }

        connect() {
            const Socket = transport();
            const socket = new Socket(this.url, this.protocols || []);
            this.socket = socket;
            socket.binaryType = this.binaryType;
            socket.onopen = () => {
                if (this.socket !== socket) return;
                this.protocol = socket.protocol;
                this.extensions = socket.extensions;
                this.open();
            };
            socket.onmessage = event => {
                if (this.socket === socket) this.deliver(new MessageEvent("message", {
                    data: event.data,
                    origin: event.origin,
                }));
            };
            socket.onerror = () => {
                if (this.socket === socket) this.deliver(new Event("error"));
            };
            socket.onclose = event => {
                if (this.socket === socket) this.finish(event);
            };
        }

        open() {
            if (this.readyState !== NativeWebSocket.CONNECTING) return;
            this.readyState = NativeWebSocket.OPEN;
            this.deliver(new Event("open"));
        }

        park() {
            if (this.readyState === NativeWebSocket.CLOSING) {
                this.finish({ code: 1006 });
                return;
            }
            this.socket = null;
            // A subscription begun as the activity stops must clear the page's handshake timer.
            this.open();
        }

        send(data) {
            if (this.readyState === NativeWebSocket.CONNECTING) {
                throw new DOMException("WebSocket is still connecting", "InvalidStateError");
            }
            this.socket?.send(data);
        }

        close(code, reason) {
            if (this.readyState >= NativeWebSocket.CLOSING) return;
            if (this.socket) {
                this.socket.close(code, reason);
                this.readyState = NativeWebSocket.CLOSING;
            } else {
                this.readyState = NativeWebSocket.CLOSING;
                Promise.resolve().then(() => {
                    if (this.readyState === NativeWebSocket.CLOSING) this.finish({ code: code || 1000, reason });
                });
            }
        }

        finish(event) {
            this.socket = null;
            this.readyState = NativeWebSocket.CLOSED;
            streams.delete(this);
            this.deliver(new CloseEvent("close", {
                code: event.code,
                reason: event.reason || "",
                wasClean: event.wasClean || false,
            }));
        }

        deliver(event) {
            this.dispatchEvent(event);
            const handler = this["on" + event.type];
            if (typeof handler === "function") handler.call(this, event);
        }
    }

    window.WebSocket = new Proxy(NativeWebSocket, {
        construct(target, args, newTarget) {
            const url = new URL(args[0], location.href);
            if (url.protocol === "ws:" && url.host === location.host && paths.has(url.pathname)) {
                return new DashboardStream(url.href, args[1]);
            }
            return Reflect.construct(target, args, newTarget);
        },
    });

    window.duckerSyncDashboardStreams = () => {
        const visible = DuckerDashboardLifecycle.isStarted();
        if (started === visible) return;
        started = visible;
        if (started) {
            for (const stream of streams) stream.connect();
        } else {
            const previousFrame = frame;
            frame = null;
            for (const stream of streams) stream.park();
            previousFrame?.remove();
        }
    };
})();
