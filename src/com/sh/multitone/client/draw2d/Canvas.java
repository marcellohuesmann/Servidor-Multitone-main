package com.sh.multitone.client.draw2d;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.event.shared.HandlerManager;
import com.google.gwt.event.shared.HandlerRegistration;
import com.google.gwt.user.client.DOM;
import com.google.gwt.user.client.ui.FlowPanel;
import com.sh.multitone.shared.voxpath.Acd;
import com.sh.multitone.shared.voxpath.App;
import com.sh.multitone.shared.voxpath.AppState;
import com.sh.multitone.shared.voxpath.MultiDigit;
import com.sh.multitone.shared.voxpath.PlayMessage;
import com.sh.multitone.shared.voxpath.RecordMessage;
import com.sh.multitone.shared.voxpath.Script;
import com.sh.multitone.shared.voxpath.Start;
import com.sh.multitone.shared.voxpath.TimeCheck;
import com.sh.multitone.shared.voxpath.Transfer;
import com.sh.multitone.shared.voxpath.VoiceMenu;
import com.sh.multitone.shared.voxpath.AppState.StateTypes;

public class Canvas extends FlowPanel {
	private HandlerManager handlerManager = new HandlerManager(null);
	private JavaScriptObject canvas;
	private String id = DOM.createUniqueId();
	private App app;
	private Map<String, AppState> stateMap = new HashMap<String, AppState>();
	
	public Canvas() {
		setStyleName("d2d-canvas");
		getElement().setId(id);
		createVoxPathShape();
	}
	
	@Override
	public void onAttach() {
		super.onAttach();
		createCanvas(id);
		newDocument();
	}
	
	public HandlerRegistration addShapeDblClickedHandler(ShapeDblClickedEventHandler handler) { return handlerManager.addHandler(ShapeDblClickEvent.TYPE, handler); }
	public HandlerRegistration addShapeRenamedHandler(ShapeRenamedEventHandler handler) { return handlerManager.addHandler(ShapeRenamedEvent.TYPE, handler); }
	
	public void newDocument() {
		app = null;
		stateMap.clear();
		
		clearCanvas();
	}
		
	public App commitChanges() {
		String start = null;
		try {
			for (AppState s : app.getStates()) {
				s.update(); 
				if (s.getType() == StateTypes.START) {
					start = s.getEntry(0).getValue();
					app.setInitialState(start);
				}
			}
		} catch (Exception e) { }
		
		return app;
	}

	public void loadApp(App app) {
		newDocument();
		
		this.app = app;
		for (AppState state : app.getStates()) {
			state.createShape();
			addToCanvas(state.getShape());
			stateMap.put(state.getName(), state);
		}
		
		for (AppState state : app.getStates()) {
			for (int i = 0; i < state.getAllConnectionSize(); i++) {
				String name = state.getEntry(i).getValue();
				if (name == null || name.isEmpty()) continue;
				JavaScriptObject target = stateMap.get(name).getShape();
				if (target == null) continue;
				JavaScriptObject source = state.getShape();				
				connectShapes(i, source, target);
			}
		}			
		
	}

	private AppState getState(VoxPathShape shape) {
		for (AppState s : app.getStates()) {
			if (s.getShape() == shape) return s;
		}
		return null;		
	}
	private void fireShapeDblClicked(VoxPathShape shape) {
		AppState state = getState(shape);
		if (state == null) return;
		handlerManager.fireEvent(new ShapeDblClickEvent(state));
	}
	
	private void fireShapeRenamed(String newName, VoxPathShape shape) {
		AppState state = getState(shape);
		if (state == null) return;
		handlerManager.fireEvent(new ShapeRenamedEvent(newName, state));
	}

	private void figureRemoved(VoxPathShape shape) {
		if (app == null) return;
		AppState state = getState(shape);
		if (state == null) return;
		app.getStates().remove(state);
	}
	
	public AppState addState(StateTypes type) {
		AppState state = null;
		switch (type) {
		case ACD:
			state = new Acd();
			break;
		case MENU:
			state = new VoiceMenu();
			break;
		case MESSAGE:
			state = new PlayMessage();
			break;
		case MULTI_DIGIT:
			state = new MultiDigit();
			break;
		case RECORD:
			state = new RecordMessage();
			break;
		case SCRIPT:
			state = new Script();
			break;
		case START:
			state = new Start();
			break;
		case TIME_CHECK:
			state = new TimeCheck();
			break;
		case TRANSFER:
			state = new Transfer();
			break;
		default:
			return null;		
		}
		state.setName(app.getUniqueName(state.getName()));
		state.createShape();
		if (type == StateTypes.START) {
			app.getStates().add(0, state);
		} else {
			app.getStates().add(state);
		}
		addToCanvas(state.getShape());
		return state;
	}
	
	public native void connectShapes(int sourceIndex, JavaScriptObject source, JavaScriptObject target) /*-{
		var c = new $wnd.draw2d.Connection();
		c.setRouter(new $wnd.draw2d.layout.connection.ManhattanBridgedConnectionRouter());
		c.setSource(source.getOutputPort(sourceIndex));
		c.setTarget(target.getInputPort(0));
		this.@com.sh.multitone.client.draw2d.Canvas::canvas.add(c);
	}-*/;
	
	public native void setReadOnly() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		var policy = new $wnd.draw2d.policy.canvas.ReadOnlySelectionPolicy();
		canvas.installEditPolicy(policy);
	}-*/;
	
	public native void setSnapToGrid(boolean enable) /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		if (enable) {
			canvas.snapToGridPolicy = new $wnd.draw2d.policy.canvas.SnapToGridEditPolicy(); 
			canvas.installEditPolicy(canvas.snapToGridPolicy);
		} else {
			canvas.uninstallEditPolicy(canvas.snapToGridPolicy);
			canvas.snapToGridPolicy = null;
		}
	}-*/;
		
	public void rebuildConnections(AppState action) {
		int currentPorts = action.getShape().getOutputPortsCount();
		int newPorts = action.getAllConnectionSize();
		VoxPathShape shape = action.getShape();		
		List<JavaScriptObject> portList = new ArrayList<JavaScriptObject>();
		for (int i = 0; i < Math.max(currentPorts, newPorts); i++) {
			if (i > currentPorts-1) {
				shape.addNamedPort(action.getEntry(i).getKey());
			} else if (i < newPorts && i < currentPorts) {
				shape.setNamedPortText(i, action.getEntry(i).getKey());
			} else {
				portList.add(shape.getPort(i));
			}				
		}		
		for (JavaScriptObject port : portList) {
			shape.removePort(port);
		}
		shape.layoutPorts();
	}

	public native void clearSelection() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;   
        canvas.selection.each(function(i,e){
            canvas.editPolicy.each(function(i,policy){
                if(typeof policy.unselect==="function"){
                    policy.unselect(canvas,e);
                }
            });
        });
	}-*/;
	
	public native String getPngImage() /*-{
		this.@com.sh.multitone.client.draw2d.Canvas::clearSelection()();		
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;		
		var reenableGrid = false;
		if (canvas.snapToGridPolicy !== null) {
			this.@com.sh.multitone.client.draw2d.Canvas::setSnapToGrid(Z)(false);
			reenableGrid = true;
		}
		
		var r = null;
		for (var i = 0; i < canvas.getFigures().getSize(); i++) {
			var f = canvas.getFigures().get(i);
			if (r == null)
				r = f.getBoundingBox();
			else
				r.merge(f.getBoundingBox());
		}
		
		var image;
		var writer = new $wnd.draw2d.io.png.Writer();
		writer.marshal(canvas, function(dataUrl, base64Image){
    		image = base64Image;
		}, r);
		
		if (reenableGrid) {
			this.@com.sh.multitone.client.draw2d.Canvas::setSnapToGrid(Z)(true);
		}
		return image;
	}-*/;
	
	private native void createCanvas(String id) /*-{
		var self = this;

		var gwtCallBacks = {
			fireDblClick:		$entry(function(figure) {
										self.@com.sh.multitone.client.draw2d.Canvas::fireShapeDblClicked(Lcom/sh/multitone/client/draw2d/VoxPathShape;)(figure);								
								}),
			fireFigureRemoved:	$entry(function(figure) {
										self.@com.sh.multitone.client.draw2d.Canvas::figureRemoved(Lcom/sh/multitone/client/draw2d/VoxPathShape;)(figure);								
								})														
		}
		
		var DblClickCanvasPolicy = $wnd.draw2d.policy.canvas.CanvasPolicy.extend({
    		init : function() {
        		this._super();
    		},
		    onDoubleClick: function(figure, mouseX, mouseY, shiftKey, ctrlKey) {
		        if(figure !== null && figure instanceof $wnd.VoxPathShape) {
		        	gwtCallBacks.fireDblClick(figure);
		        }
		    }
		});

		// Override the default connection type. This is used during drag&drop operations of ports.
		var createConnection = function(sourcePort, targetPort){
	   		// return my special kind of connection
	   		var con = new $wnd.draw2d.Connection();
	   		con.setRouter(new $wnd.draw2d.layout.connection.ManhattanBridgedConnectionRouter());
	   		return con;
		};

		var canvas = new $wnd.draw2d.Canvas(id);
		// Install a special policy into the canvas to use my own implementation of connection if we drag&drop a port
		canvas.installEditPolicy(new $wnd.draw2d.policy.connection.DragConnectionCreatePolicy({
			createConnection: createConnection
		}));
		canvas.snapToGridPolicy = new $wnd.draw2d.policy.canvas.SnapToGridEditPolicy(); 
		canvas.installEditPolicy(canvas.snapToGridPolicy);
		canvas.installEditPolicy(new DblClickCanvasPolicy());
		
		canvas.on("figure:remove", function(emitter, event) {
			gwtCallBacks.fireFigureRemoved(event.figure);
		});
		
		this.@com.sh.multitone.client.draw2d.Canvas::canvas = canvas;
	}-*/;
		
	private native void clearCanvas() /*-{
		this.@com.sh.multitone.client.draw2d.Canvas::canvas.clear();
	}-*/;
	
	private native void addToCanvas(VoxPathShape shape) /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		if (shape.x === -1 && shape.y === -1) {
			var e = $doc.getElementById(this.@com.sh.multitone.client.draw2d.Canvas::id).parentNode;
			canvas.add(shape, e.scrollLeft + 10, e.scrollTop + 10);  
		} else {
			canvas.add(shape);
		}
	}-*/;

	public native void resizeCanvas(int width, int height) /*-{
		var rect = new $wnd.draw2d.geo.Rectangle(0,0,width,height);
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		if (typeof canvas === 'undefined')
			return; 
		canvas.setDimension(rect);
	}-*/;	

	public native void zoomIn() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		canvas.setZoom(canvas.getZoom()*0.7,true);
	}-*/;

	public native void zoomOut() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		canvas.setZoom(canvas.getZoom()*1.3,true);
	}-*/;
	
	public native void zoomReset() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas;
		canvas.setZoom(1.0,true);
	}-*/;

	private native void createVoxPathShape() /*-{
		if (typeof $wnd.VoxPathShape !== 'undefined') {
			return;
		}
		
		var TopInputPortLocator = $wnd.draw2d.layout.locator.PortLocator.extend({
    		NAME : "TopInputPortLocator",     
		    init: function( ) {
		      this._super();
		    },    
    		relocate: function(index, figure) {
        		var node = figure.getParent();        
        		var dividerFactor = 1;
        		var thisNAME = this.NAME;
        		var portIndex =1;
        		node.getPorts().each(function(i,p){
        			portIndex = (p===figure)?dividerFactor:portIndex;
        			dividerFactor += p.getLocator().NAME === thisNAME?1:0;
        		});
        		this.applyConsiderRotation( figure, (node.getWidth()/dividerFactor)*portIndex, 0);
    		}    
		});	
			
		var BottomOutputPortLocator = $wnd.draw2d.layout.locator.PortLocator.extend({
    		NAME : "BottomOutputPortLocator",    
		    init: function( ) {
		      this._super();
		    },    
		    relocate: function(index, figure) {
				var node = figure.getParent();
		        var dividerFactor = 1;
		        var thisNAME = this.NAME;
		        var portIndex =1;
		        node.getPorts().each(function(i,p){
		        	portIndex = (p===figure)?dividerFactor:portIndex;
		        	dividerFactor += p.getLocator().NAME === thisNAME?1:0;
		        });
		        this.applyConsiderRotation( figure, (node.getWidth()/dividerFactor)*portIndex, node.getHeight());
		    }		    
		});
		
		var TooltipPort = $wnd.draw2d.OutputPort.extend({
    		init: function(name, toolTipText) {
      			this._super();
      			this.name = name;
				this.tooltip = null;
				this.tooltipText = toolTipText;
    		},
    		onMouseEnter: function(){ this.showTooltip(); $wnd.draw2d.OutputPort.prototype.onMouseEnter.call(this);},
    		onMouseLeave: function(){ this.hideTooltip(); $wnd.draw2d.OutputPort.prototype.onMouseLeave.call(this);},
    		setPosition: function(x,y){ this._super(x,y); this.positionTooltip(x, y); },
    		hideTooltip:function(){    			
    			this.tooltip.fadeOut(300, function() {
            		$wnd.$(this).remove();
        		});
    			this.tooltip = null; },
    		showTooltip:function(){
    			this.tooltip= $wnd.$('<div class="tooltip">' + this.tooltipText + '</div>').appendTo('body').hide().fadeIn(500);
				this.positionTooltip();
			},
    		positionTooltip: function() { 
        		if( this.tooltip==null){ return; } 
        		var width =  this.tooltip.outerWidth(true);
        		var parent = this.getParent();
		        var pos = this.canvas.fromCanvasToDocumentCoordinate(
		                this.getAbsoluteX()+this.getWidth()/2 - width/2 - 4,
		                this.getAbsoluteY()+this.getHeight() + 4);
		        // remove the scrolling part from the tooltip because the tooltip is placed
		        // inside the scrolling container
		        pos.x +=this.canvas.getScrollLeft();
		        pos.y +=this.canvas.getScrollTop();
		        this.tooltip.css({'top': pos.y, 'left': pos.x});
			},
			setTooltipText: function(newText) {this.tooltipText = newText;}    
		});
		
		var GenericIcon = $wnd.draw2d.shape.icon.Icon.extend({
		    init: function(attr, setter, getter ) {
		      this._super($wnd.$.extend({width:attr.width,height:attr.height},attr), setter, getter);
		      this.path = attr.path;
		      this.attr({bgColor:attr.iconColor});		      
		    },
		    createSet: function() {
		        var p = this.canvas.paper.path(this.path);
		        return p;
		    }
		});
		
		var thisCanvas = this;
		var gwtCallBacks = {
			fireRenamed: $entry(function(newName, figure) { 
							thisCanvas.@com.sh.multitone.client.draw2d.Canvas::fireShapeRenamed(Ljava/lang/String;Lcom/sh/multitone/client/draw2d/VoxPathShape;)(newName, figure);
						 })
		};
		
		$wnd.VoxPathShape = $wnd.draw2d.shape.basic.Rectangle.extend({
			init:function(attr) {
				this._super(attr);
      			var self = this;
      			this.label = new $wnd.draw2d.shape.basic.Label({
      				text: attr.label, 
      				color:"#0d0d0d", 
      				fontColor:"#0d0d0d", 
      				bgColor: "#ffffff"
      			});
      			var commitListener = {
      				onCommit: function(){
      					gwtCallBacks.fireRenamed(self.label.getText(), self); 
      				}, 
      				onCancel: function() { }
      			};      			
      			this.label.installEditor(new $wnd.draw2d.ui.LabelInplaceEditor(commitListener));    
      			this.image = new GenericIcon({
      				path: attr.iconPath, 
      				iconColor: attr.iconColor,
      				width: 24, 
      				height: 24 
      			});
				var MyCustomLocator = $wnd.draw2d.layout.locator.Locator.extend({
		        	init: function( ){
		          		this._super();
		        	},    
		        	relocate: function(index, target){
		        		var parent = target.getParent();
		        		var w = parent.getWidth();
		        		var h = parent.getHeight();
		        		if (index == 0) {
		            		target.setPosition((w - target.getWidth()) / 2, 0);
		        		} else {
		        			var hl = self.label.getHeight();
		        			target.setPosition( (w - target.getWidth()) / 2, hl + (h-hl - target.getHeight()) / 2);
		        		}
		        	}
		    	});
      			this.add(this.label, new MyCustomLocator(this));      			
      			this.add(this.image, new MyCustomLocator(this));
      			this.label.on("resize", function() {
      				self.setMinWidth(Math.max(100, self.label.getWidth()));
      			});
      			setTimeout(function() {
      				self.label.fireEvent("resize");      			
      			}, 0);
    		},    
    		getLabel:function(){
    			return this.label.getText();
    		},    
    		setLabel: function(text){
    			this.label.setText(text);
    		},
    		createInputPort: function() {
    			this.createPort("input", new TopInputPortLocator());
    		},
    		createOutputPort: function() {
    			this.createPort("output", new BottomOutputPortLocator()).setMaxFanOut(1);
    		},
    		createNamedOutputPort: function(text) {
    			var count = this.outputPorts.getSize();
    			var type = "output";
    			var newPort = new TooltipPort(type, text);    			
    			this.addPort(newPort, new BottomOutputPortLocator());
    			newPort.setName(type+count);
    			newPort.setMaxFanOut(1);
    			this.setDimension(this.width,this.height);
    		}
		});		
	}-*/;

	public native void dump() /*-{
		var canvas = this.@com.sh.multitone.client.draw2d.Canvas::canvas; 
		var writer = new $wnd.draw2d.io.json.Writer();
 		writer.marshal(canvas, function(json) {
    		// convert the json object into string representation
    		var jsonTxt = JSON.stringify(json,null,2);
    		console.log(jsonTxt);
 		});
	}-*/;
}
