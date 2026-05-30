
const EXTENSION = "5000";
const USERNAME = "12345";
const PASSWORD = "12345";
const CONNECT_PASSWORD = "1@multitone";

let debug = false;

let connectButton;
let wsInput;
let extensionInput;
let usernameInput;
let passwordInput;
let agentInput;
let groupsInput;
let pauseSelect;
let currentInput;
let lastInput;
let tasksEl;
let taskPanel;
let taskButtons;
let stepInput;
let stepTimeInput;
let priorityInput;
let soundInput;
let iconInput;
let notificationInput;
let rejectionSelect;
let obstacleSelect;
let eventTable;
let transportTable;

let log;
let ws;
let tasks;
let agent;
let salt;

class States {
  static Null = new States("Null");
  static Connect = new States("Connect");
  static Login = new States("Login");
  static Connected = new States("Connected");
  static TaskRequest = new States("TaskRequest");
  static PauseRequest = new States("PauseRequest");
  static LoginRequest = new States("LoginRequest");
  static LogoutRequest = new States("LogoutRequest");
  constructor(name) {
    this.name = name
  }
}

class Log {
  static INFO = new Log("INFO");
  static ERROR = new Log("ERROR");
  static RX = new Log("RX");
  static TX = new Log("TX");
  constructor(name) {
    this.name = name
  }
}

let state = States.Null;

const run = () => {

  wsInput = document.getElementById("api-mobile-ws");
  extensionInput = document.getElementById("extension");
  usernameInput = document.getElementById("username");
  passwordInput = document.getElementById("password");
  connectButton = document.getElementById("connect");
  agentInput = document.getElementById("agent");
  groupsInput = document.getElementById("groups");
  pauseSelect = document.getElementById("pauses");
  lastInput = document.getElementById("last");
  currentInput = document.getElementById("current");
  tasksEl = document.getElementById("tasks");
  taskPanel = document.getElementById("task");
  taskButtons = document.getElementById("task-buttons");
  stepInput = document.getElementById("step");
  stepTimeInput = document.getElementById("stepTime");
  priorityInput = document.getElementById("priority");
  soundInput = document.getElementById("sound");
  iconInput = document.getElementById("icon");
  notificationInput = document.getElementById("notification");
  rejectionSelect =  document.getElementById("rejections");
  obstacleSelect =  document.getElementById("obstacles");
  eventTable = document.getElementById("event");
  transportTable = document.getElementById("transport");

  log = document.getElementById("log");

  wsInput.value = window.location.protocol.replaceAll("http", "ws") + "//" + window.location.host + "/handset";
  extensionInput.value = EXTENSION;
  usernameInput.value = USERNAME;
  passwordInput.value = PASSWORD;

  connectButton.addEventListener('click', (event) => {
    if (connectButton.textContent == "Connect") {
      connect();
    } else {
      disconnect();
    }
  });

  updateFrontend(false);
}

const clear = () => {
  log.innerHTML = "";
}

const pad = (n,s=2,f="0") => (`${new Array(s).fill(f)}${n}`).toString().replaceAll(",", "").slice(-s);

const getFullTimestamp = () => {  
  const d = new Date();  
  return `${pad(d.getFullYear(),4)}-${pad(d.getMonth()+1)}-${pad(d.getDate())} ${pad(d.getHours())}:${pad(d.getMinutes())}:${pad(d.getSeconds())}.${pad(d.getMilliseconds(),3)}`;
}

const append = (msg, level) => {
  const l = document.createElement("pre");  
  l.classList.add(level.name.toLowerCase());
  const line = `${getFullTimestamp()} ${pad(level.name, 5, " ")} ${msg}`;
  l.append(line);
  log.append(l);
  log.scrollTop = log.scrollHeight;
  if (level == Log.ERROR) {
    console.error(line);
  } else {
    console.log(line);
  }
}

const send = (o) => {
  const msg = JSON.stringify(o);
  append(msg, Log.TX);
  ws.send(msg);
}

const connect = () => {
  clear();

  append(`Connecting to ${wsInput.value}`, Log.INFO);

  ws = new WebSocket(wsInput.value);

  connectButton.disabled = true;

  ws.onopen = (event) => {
    append("Connected!", Log.INFO);
  };

  ws.onmessage = (event) => {
    append(event.data, Log.RX);

    if (state != States.Null) {
      const unsolicitedAction = JSON.parse(event.data);
      if (unsolicitedAction.tasks) {
        try {
          tasks = unsolicitedAction.tasks;
          updateTasks();
          send( { tasks: "ACK" } );
        } catch (e) {
          console.error(e);
          append("Tasks error:" + e, Log.ERROR);
        }
        return;
      } else if (unsolicitedAction.notification) {
        try {
          switch (unsolicitedAction.notification.type) {
            case "EVENT":
              Toastify({
                text: `<h1>EVENT ${unsolicitedAction.notification.event.type}</h1>${unsolicitedAction.notification.message}`,
                escapeMarkup: false,
                duration: 10000,
              }).showToast();              
              break;
            case "TRANSPORT":
              Toastify({
                text: `<h1>TRANSPORT</h1>${unsolicitedAction.notification.message}`,
                escapeMarkup: false,
                duration: 10000,
              }).showToast();
              break;
            default:
              Toastify({
                text: `<h1>${unsolicitedAction.notification.title}</h1>${unsolicitedAction.notification.message}`,
                escapeMarkup: false,
                duration: 10000,
              }).showToast();
              break;
          }
          send( { notification: { id: unsolicitedAction.notification.id, result: "SUCCESS" } } );
        } catch (e) {
          console.error(e);
          append("Notification error:" + e, Log.ERROR);
        }
        return;
      } else if (unsolicitedAction.pauseUpdate) {
        try {
          const pauses = { 0: "Disable", 1: "1" };
          unsolicitedAction.pauseUpdate.minutes.forEach( p => {
            pauses[p] = p;
          });
          addToSelect(pauseSelect, pauses);
          currentInput.value = unsolicitedAction.pauseUpdate.current;
          lastInput.value = unsolicitedAction.pauseUpdate.last;
          send( { pauseUpdate: "ACK" } );
        } catch (e) {
          console.error(e);
          append("Pause update error:" + e, Log.ERROR);
        }
        return;
      } else if (unsolicitedAction.serverLogin) {
        try {
          agent = unsolicitedAction.serverLogin.agent;
          tasks = unsolicitedAction.serverLogin.tasks;
          updateAgent();
          updateTasks();
          send( { serverLogin: "OK" } );
        } catch (e) {
          console.error(e);
          append("Login error:" + e, Log.ERROR);
          disconnect();  
        }
        return;
	  } else if (unsolicitedAction.serverLogout) {
		agent = null;
  		updateAgent();
  		send( { serverLogout: "OK" } );
		return;
      } else if (unsolicitedAction.keepAlive) {
        send( { 
          keepAlive: { 
              charging: document.getElementById("charging").checked, 
              signal: document.getElementById("signal").value, 
              battery: document.getElementById("battery").value
          }
        });
        return;
      }                  
    }

    switch (state) {
      case States.Null:
        const auth = JSON.parse(event.data);
        if (auth.salt) {
          salt = auth.salt;
  
          const authenticateRequest = {
            authenticate: {
              extension: extensionInput.value,
              password: md5(auth.salt + CONNECT_PASSWORD),
              stats: { 
                charging: document.getElementById("charging").checked, 
                signal: document.getElementById("signal").value, 
                battery: document.getElementById("battery").value
              }
            }
          }
          send(authenticateRequest);
          state = States.Connect;
        } else {
          append("Invalid authenticate request", Log.ERROR);
          disconnect();
        }
        break;
      case States.Connect:
        const authenticateResult = JSON.parse(event.data);
        if (authenticateResult.authenticate && authenticateResult.authenticate.result) {
          if (authenticateResult.authenticate.result != "SUCCESS") {
            append("Authenticate error:" + authenticateResult.authenticate.message, Log.ERROR);
            disconnect();
          } else {
            try {
              if (authenticateResult.authenticate.agent) {
                agent = authenticateResult.authenticate.agent;
                tasks = authenticateResult.authenticate.tasks;
              } else {
                agent = null;
                tasks = [];
              }
            } catch (e) {
              console.error(e);
              append("Authenticate error:" + e, Log.ERROR);
              disconnect();  
            }
            updateFrontend(true);
            updateAgent();
            updateTasks();
            state = States.Connected;          
          }
        } else {
          append("Invalid authenticate response", Log.ERROR);
          disconnect();
        }
        break;
      case States.LoginRequest:
        const loginResult = JSON.parse(event.data);
        if (loginResult.login && loginResult.login.result) {
          if (loginResult.login.result != "SUCCESS") {
            append("Login error:" + loginResult.login.message, Log.ERROR);
            disconnect();
          } else {
            try {
              agent = loginResult.login.agent;
              tasks = loginResult.login.tasks;
              updateAgent();
              updateTasks();
            } catch (e) {
              console.error(e);
              append("Login error:" + e, Log.ERROR);
              disconnect();  
            }
            state = States.Connected;          
          }
        } else {
          append("Invalid login response", Log.ERROR);
          disconnect();
        }
        break;
      case States.TaskRequest:
        const actionResult = JSON.parse(event.data);
        if (actionResult.task && actionResult.task.result) {
          if (actionResult.task.result != "SUCCESS") {
            append("Action error:" + actionResult.task.message, Log.ERROR);
            disconnect();
          } else {
            try {
              tasks = actionResult.task.tasks;
              updateTasks();
            } catch (e) {
              console.error(e);
              append("Action error:" + e, Log.ERROR);
            }
            state = States.Connected;          
          }
        } else {
          append("Invalid action response", Log.ERROR);
        }
        break;
      case States.PauseRequest:
          const pauseResult = JSON.parse(event.data);
          if (pauseResult.pause && pauseResult.pause.result) {
            if (pauseResult.pause.result != "SUCCESS") {
              append("Pause error:" + pauseResult.pause.message, Log.ERROR);
            } else {
              try {
                currentInput.value = pauseResult.pause.current ? pauseResult.pause.current : "0";
                lastInput.value = pauseResult.pause.last ? pauseResult.pause.last : "0";
              } catch (e) {
                console.error(e);
                append("Pause error:" + e, Log.ERROR);
              }
            }
          } else {
            append("Invalid pause response", Log.ERROR);
          }
          state = States.Connected;          
          break;
      case States.LogoutRequest:
          const logoutResult = JSON.parse(event.data);
          if (logoutResult.logout && logoutResult.logout.result) {
            if (logoutResult.logout.result != "SUCCESS") {
              append("Logout error:" + logoutResult.logout.message, Log.ERROR);
            } else {
              agent = null;
              updateAgent();
            }
          } else {
            append("Invalid logout response", Log.ERROR);
          }
          state = States.Connected;  
          break;        
      case States.Connected:
        break;
      }       
  };

  ws.onclose = (event) => {
    append(`Closed: code=${event.code} reason=${event.reason} wasClean=${event.wasClean}`, Log.INFO);
    disconnect();
  };

  ws.onerror = (event) => {
    append(`Error: ${event}`, Log.ERROR);
    disconnect();
  };
}

const disconnect = () => {
  ws.close();
  tasks = null;
  state = States.Null;
  agentInput.value = "";
  groupsInput.value = "";
  pauseSelect.value = "";
  currentInput.value = "";
  lastInput.value = "";
  tasksEl.innerHTML = "";
  taskPanel.classList.add("hide");
  taskButtons.classList.add("hide");
  updateFrontend(false);
}

const updateFrontend = (connected) => {
  wsInput.disabled = connected;
  extensionInput.disabled = connected;
  usernameInput.disabled = connected;
  passwordInput.disabled = connected;  
  connectButton.textContent = connected ? "Disconnect" : "Connect";
  connectButton.disabled = false;
  const td = document.getElementById("connectButtons");
  td.classList.remove("disconnected");
  td.classList.remove("connected");
  td.classList.add(connected ? "connected" : "disconnected");
}

const updateAgent = () => {
  if (agent) {
    agentInput.value = agent.name;
    groupsInput.value = agent.groups.map(o=>o.name);
    const pauses = { 0: "Disable", 1: "1" };
    agent.pause.minutes.forEach( p => {
      pauses[p] = p;
    });
    addToSelect(pauseSelect, pauses);
    currentInput.value = agent.pause.current;
    lastInput.value = agent.pause.last;
    document.getElementById("pause").disabled = false;
    document.getElementById("login").textContent = "Logout";
  } else {
    agentInput.value = "";
    groupsInput.value = "";
    pauseSelect.innerHTML = "";
    currentInput.value = "";
    lastInput.value = "";  
    document.getElementById("pause").disabled = true;
    document.getElementById("login").textContent = "Login";
  }
}

const updateTasks = () => {
  if (tasks.length > 0) debug = true;
  //if (tasks.length == 0 && debug) return;
  
  let radios = "";
  tasks.forEach( t => {
    radios += `<input type="radio" name="taskRadio" onclick="changeTask(this);" value="${t.id}">${t.name}</input>`;
  });
  tasksEl.innerHTML = radios;
  if (radios == "") {
    taskPanel.classList.add("hide");
    taskButtons.classList.add("hide");
  } else {
    taskPanel.classList.remove("hide");
    taskButtons.classList.remove("hide");
    const radio = document.querySelector(`input[value="${tasks[0].id}"]`);
    radio.checked = true;
    changeTask(radio);
  }
  
}

const changeTask = (radio) => {
  const found = tasks.find((t) => t.id == radio.value);
  if (!found) {
    console.error(`Task ${radio.value} not found`);
    return;
  }
  stepInput.value = found.step;
  stepTimeInput.value = found.stepTime;
  priorityInput.value = found.priority;
  soundInput.value = found.sound;
  iconInput.value = found.icon;
  notificationInput.value = found.notificationTime ? found.notificationTime : "";  
  addToSelect(rejectionSelect, found.rejections);
  addToSelect(obstacleSelect, found.obstacles);
 
  eventTable.classList.add("hide");
  transportTable.classList.add("hide");
  if (found.type == "EVENT") {
    eventTable.classList.remove("hide");
    document.getElementById("event-type").value = found.event.type;
    document.getElementById("event-location").value = getLocation(found.event.location);
  } else if (found.type == "TRANSPORT") {
    transportTable.classList.remove("hide");
    document.getElementById("transport-source").value = getLocation(found.transport.srcLocation);
    document.getElementById("transport-destination").value = getLocation(found.transport.dstLocation);
    document.getElementById("transport-type").value = found.transport.type;
    document.getElementById("transport-reason").value = found.transport.reason;
    document.getElementById("transport-precautions").value = found.transport.precautions ? "YES" : "NO";
    document.getElementById("transport-remarks").value = found.transport.remarks;
    document.getElementById("patient-name").value = found.transport.patient.name;
    document.getElementById("patient-bd").value = found.transport.patient.birthDate;
    document.getElementById("patient-hisid").value = found.transport.patient.hisId;
  }

  let buttons = [];
  switch(found.step) {
    case "ACCEPT":
	  if (found.responseModes.includes("REJECT")) {
      	buttons = [ "ACCEPT", "REJECT" ];		
	  } else {
        buttons = [ "ACCEPT" ];
	  }
      break;
    case "START":
	  buttons = [ "START" ];
      if (found.allowCancelAccept) {
      	buttons.push("CANCEL");
      } 
      if (Object.keys(found.obstacles).length > 0) {
		buttons.push("OBSTACLE");
	  }
      break;
    default:
      buttons = [ "FINISH" ];
      break;
  }
  const all = [ "ACCEPT", "REJECT", "START", "OBSTACLE", "CANCEL", "FINISH" ];  
  all.forEach( b => {
    const button = document.getElementById(b.toLowerCase());
    button.classList.remove("hide");
    if (!buttons.includes(b)) button.classList.add("hide");
  });
}

const addToSelect = (select, data) => {
  select.innerHTML = "";
  if (!data) return;
  for (const [key, value] of Object.entries(data)) {
    const opt = document.createElement('option');
    opt.value = key;
    opt.innerHTML = value;
    select.appendChild(opt);
  }
}

const action = (button) => {
  const taskId = document.querySelector('input[name=taskRadio]:checked').value;
  if (!taskId) return;
  const taskAction = {
    task: {
      id: taskId
    }
  };

  switch (button.innerText) {
    case "REJECT":
      try {
		taskAction.task.rejection = rejectionSelect.options[rejectionSelect.selectedIndex].value;
	  } catch (e) {		
	  } 
    case "ACCEPT":
    case "START":
    case "FINISH":
      taskAction.task.response = button.innerText;
      break;
    case "CANCEL":
      taskAction.task.response = null;
      break;
    case "OBSTACLE":
	  taskAction.task.response = "START";
      taskAction.task.obstacle = obstacleSelect.options[obstacleSelect.selectedIndex].value;
      break; 
  }

  send(taskAction);
  state = States.TaskRequest;
}

const pause = (button) => {  
  const pauseRequest = {
    pause: {
      minutes: pauseSelect.options[pauseSelect.selectedIndex].value 
    }
  };
  send(pauseRequest);
  state = States.PauseRequest;
}

const login = (button) => {
  if (button.textContent == "Login") {
    const loginRequest = {
      login: {
        user: usernameInput.value,
        password: md5(salt + passwordInput.value)
      }
    };
    send(loginRequest);
    state = States.LoginRequest;  
  } else {
    const logoutRequest = {
      logout: 1
    };
    send(logoutRequest);
    state = States.LogoutRequest;  
  }
}

const getLocation = (location) => {
  return `Unidade: ${location.building} Ala: ${location.ward} Quarto: ${location.room} Leito: ${location.bed}`;
}