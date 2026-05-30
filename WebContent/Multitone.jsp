<%@ page import="com.sh.multitone.server.util.Config" %>
<!doctype html>
<html>
<head>
<meta http-equiv="content-type" content="text/html; charset=UTF-8">
<meta name="viewport" content="width=device-width, initial-scale=1.0">
<link rel="icon" href="/favicon.ico" />
<link rel="icon" type="image/png" sizes="32x32" href="/favicon-32x32.png" />
<link rel="icon" type="image/png" sizes="96x96" href="/favicon-96x96.png" />
<link rel="icon" type="image/png" sizes="16x16" href="/favicon-16x16.png" />
<title><%=Config.get("custom.title")%> :: <%=Config.get("window.title")%></title>
<script type="text/javascript" src="multitone/multitone.nocache.js"></script>
<script type="text/javascript" src="js/jquery-1.11.3.min.js"></script>
<script type="text/javascript" src="js/highcharts.js"></script>
<!-- <script type="text/javascript" src="js/hc-title-plugin.js"></script> -->
<script type="text/javascript" src="js/exporting.js"></script>
<script src="js/draw2d/shifty.js"></script>
<script src="js/draw2d/raphael.js"></script>
<script src="js/draw2d/jquery.autoresize.js"></script>
<script src="js/draw2d/jquery-touch_punch.js"></script>
<script src="js/draw2d/jquery.contextmenu.js"></script>
<script src="js/draw2d/rgbcolor.js"></script>
<script src="js/draw2d/canvg.js"></script>
<script src="js/draw2d/Class.js"></script>
<script src="js/draw2d/json2.js"></script>
<script src="js/draw2d/pathfinding-browser.min.js"></script>
<script src="js/draw2d/draw2d.js"></script>    
<script src="js/ace/ace.js" type="text/javascript" charset="utf-8"></script>
<script src="js/ace/theme-twilight.js" type="text/javascript" charset="utf-8"></script>
<script src="js/ace/mode-javascript.js" type="text/javascript" charset="utf-8"></script>
	
<script>
var windowTitle='<%=Config.get("window.title")%>';
var customLogo='<%=Config.get("custom.logo")%>';
var customTitle='<%=Config.get("custom.title")%>';
</script>

<!-- fullcalendar -->
<link href='js/cal/core/main.css' rel='stylesheet' />
<link href='js/cal/timeline/main.css' rel='stylesheet' />
<link href='js/cal/resource-timeline/main.css' rel='stylesheet' />
<script src='js/cal/core/main.js'></script>
<script src='js/cal/core/locales/pt-br.js'></script>
<script src='js/cal/interaction/main.js'></script>
<script src='js/cal/timeline/main.js'></script>
<script src='js/cal/resource-common/main.js'></script>
<script src='js/cal/resource-timeline/main.js'></script>
<!-- fullcalendar -->

<link rel="stylesheet" type="text/css" href="ext-gwt/css/gxt-all.css" />
</head>
<body>
	<iframe src="javascript:''" id="__gwt_historyFrame" tabIndex='-1' style="position: absolute; width: 0; height: 0; border: 0"></iframe>
	<div id="login-form" style="display: none;">
		<form id="login_form" action="javascript:;">
			<input type="text" name="username" id="login_username" /> 
			<input type="password" name="password" id="login_password" />
			<button type="submit" id="login_submit">Login</button>
		</form>
		<!-- Botao Painel v2.0 injetado via JS -->
		<script>
			(function () {
				var PAINEL_URL = '/painel_v2/index.html';
				var PAINEL_IMG = '/monitor_panel_icon.png';
				var PAINEL_BTN_ID = 'painel-v2-shortcut-btn';
				function injectPainelButton() {
					if (document.getElementById(PAINEL_BTN_ID)) return;
					var menu = document.querySelector('.panel-menu');
					if (!menu || menu.querySelectorAll('img').length === 0) return;
					var refImg = menu.querySelector('img');
					var img = refImg.cloneNode(false);
					img.id = PAINEL_BTN_ID;
					img.src = PAINEL_IMG;
					img.title = 'Painel';
					img.alt = 'Painel';
					img.style.cursor = 'pointer';
					img.addEventListener('click', function () { window.open(PAINEL_URL, '_blank'); });
					menu.appendChild(img);
				}
				var obs = new MutationObserver(function () { injectPainelButton(); });
				obs.observe(document.body, { childList: true, subtree: true });
				setInterval(function () { injectPainelButton(); }, 500);
			})();
		</script>
	</body>
</html>
