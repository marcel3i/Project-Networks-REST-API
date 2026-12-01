// Browser side of the parking tracker. It only talks to the WebSocket application:
// it never calls the REST service and never knows its token, and it never polls.
// Every change arrives through the socket, and the page always shows the last zoneState received.

// DOM elements
const connectionStatus = document.querySelector('#connection_status');
const serviceBanner = document.querySelector('#service_banner');
const errorBanner = document.querySelector('#error_banner');
const zoneSelection = document.querySelector('#zone_selection');
const zonesWaiting = document.querySelector('#zones_waiting');
const zoneButtons = document.querySelector('#zone_buttons');
const zoneView = document.querySelector('#zone_view');
const zoneName = document.querySelector('#zone_name');
const panelEmpty = document.querySelector('#panel_empty');
const panelCards = document.querySelector('#panel_cards');
const catalogueRows = document.querySelector('#catalogue_rows');
const catalogueEmpty = document.querySelector('#catalogue_empty');

// Zone id -> display name, from the "zones" message
const zoneNames = new Map();

// The address comes from the page itself, so the app works on any machine and port
// (the course example hardcodes ws://localhost:8080/...)
const protocol = window.location.protocol === 'https:' ? 'wss:' : 'ws:';
const contextPath = window.location.pathname.substring(0, window.location.pathname.lastIndexOf('/'));
const socket = new WebSocket(protocol + '//' + window.location.host + contextPath + '/actions');

socket.onopen = () => { connectionStatus.textContent = 'connected'; };
socket.onclose = () => { connectionStatus.textContent = 'disconnected - reload the page'; };
socket.onmessage = onMessage;

function onMessage(event) {
    const message = JSON.parse(event.data);
    switch (message.action) {
        case 'zones':
            showZones(message.zones);
            break;
        case 'zoneState':
            serviceBanner.hidden = true; // fresh data: the service works again
            showZoneState(message);
            break;
        case 'serviceUnavailable':
            serviceBanner.textContent = message.message;
            serviceBanner.hidden = false;
            break;
        case 'error':
            showError(message.message);
            break;
    }
}

function send(message) {
    socket.send(JSON.stringify(message));
}

// ---- Step 1: zone selection ----

function showZones(zones) {
    zoneNames.clear();
    zoneButtons.replaceChildren();
    for (const zone of zones) {
        zoneNames.set(zone.id, zone.name);
        const button = document.createElement('button');
        button.textContent = zone.name;
        button.onclick = () => send({ action: 'selectZone', zone: zone.id });
        zoneButtons.appendChild(button);
    }
    zonesWaiting.hidden = zones.length > 0;
}

// ---- Step 2: catalogue and shared panel ----

// The whole view is rebuilt from each state: simple, and never out of step with the server
function showZoneState(state) {
    zoneSelection.hidden = true;
    zoneView.hidden = false;
    zoneName.textContent = zoneNames.get(state.zone) || state.zone;

    const trackedIds = new Set();
    for (const parking of state.tracked) {
        trackedIds.add(parking.id);
    }
    showPanel(state.tracked);
    showCatalogue(state.catalogue, trackedIds);
}

function showPanel(tracked) {
    panelCards.replaceChildren();
    panelEmpty.hidden = tracked.length > 0;
    for (const parking of tracked) {
        const card = document.createElement('div');
        card.className = 'card';

        const spaces = element('p', parking.availableSpaces + ' / ' + parking.capacity);
        spaces.className = parking.availableSpaces === 0 ? 'spaces full' : 'spaces';

        card.append(
            element('h3', parking.name),
            spaces,
            element('p', 'Capacity: ' + parking.capacity),
            element('p', 'Available spaces: ' + parking.availableSpaces),
            element('p', 'Last update: ' + formatTime(parking.lastUpdated)),
            actionButton('Untrack', 'untrack', parking.id, true));
        panelCards.appendChild(card);
    }
}

function showCatalogue(catalogue, trackedIds) {
    catalogueRows.replaceChildren();
    catalogueEmpty.hidden = catalogue.length > 0;
    for (const parking of catalogue) {
        const tracked = trackedIds.has(parking.id);
        const row = document.createElement('tr');
        if (tracked) {
            row.className = 'tracked';
        }

        const tracking = document.createElement('td');
        if (tracked) {
            const badge = element('span', 'Tracked');
            badge.className = 'badge';
            tracking.append(badge, actionButton('Untrack', 'untrack', parking.id, true));
        } else {
            tracking.append(actionButton('Track', 'track', parking.id, false));
        }

        row.append(
            element('td', parking.name),
            element('td', parking.capacity),
            element('td', parking.availableSpaces),
            tracking);
        catalogueRows.appendChild(row);
    }
}

// ---- Helpers ----

// textContent (not innerHTML): a parking name is shown as text, never run as HTML or script
function element(tag, text) {
    const node = document.createElement(tag);
    node.textContent = text;
    return node;
}

// The page does not change itself on click: it waits for the new zoneState from the server,
// which every user of the zone receives at the same time
function actionButton(label, action, parkingId, secondary) {
    const button = element('button', label);
    if (secondary) {
        button.className = 'secondary';
    }
    button.onclick = () => send({ action: action, parkingId: parkingId });
    return button;
}

// The server sends UTC (ISO-8601); the browser shows the user's local date and time
function formatTime(isoTimestamp) {
    return new Date(isoTimestamp).toLocaleString();
}

// A rejected operation is shown for a few seconds; a newer error replaces it and restarts the timer
let errorTimer = null;

function showError(text) {
    errorBanner.textContent = text;
    errorBanner.hidden = false;
    clearTimeout(errorTimer);
    errorTimer = setTimeout(() => { errorBanner.hidden = true; }, 5000);
}
