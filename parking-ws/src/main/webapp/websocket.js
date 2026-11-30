// DOM elements
const connectionStatus = document.querySelector('#connection_status');

// The address comes from the page itself, so the app works on any machine and port
// (the course example hardcodes ws://localhost:8080/...)
const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
const contextPath = window.location.pathname.substring(0, window.location.pathname.lastIndexOf('/'));
const socket = new WebSocket(protocol + '//' + window.location.host + contextPath + '/actions');

socket.onmessage = onMessage;
socket.onclose = () => { connectionStatus.textContent = 'closed'; };

function onMessage(event) {
    const message = JSON.parse(event.data);
    if (message.action === 'connected') {
        connectionStatus.textContent = 'connected';
    }
}
