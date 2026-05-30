package com.sh.multitone.client.draw2d;

import com.google.gwt.core.client.JavaScriptObject;
import com.google.gwt.core.client.JsArrayString;
import com.sh.multitone.shared.voxpath.AppState;

public class VoxPathShape extends JavaScriptObject {
	protected VoxPathShape() {}

	public static native VoxPathShape create(AppState state) /*-{		
		var type = state.@com.sh.multitone.shared.voxpath.AppState::getType()();		
		var typeName = type.@com.sh.multitone.shared.voxpath.AppState.StateTypes::name()();
		var shape = new $wnd.VoxPathShape({
			label: state.@com.sh.multitone.shared.voxpath.AppState::getName()(),
			bgColor: type.@com.sh.multitone.shared.voxpath.AppState.StateTypes::color,
			iconColor: type.@com.sh.multitone.shared.voxpath.AppState.StateTypes::iconColor,
			iconPath: type.@com.sh.multitone.shared.voxpath.AppState.StateTypes::iconPath,
			x: state.@com.sh.multitone.shared.voxpath.AppState::getX()(),
			y: state.@com.sh.multitone.shared.voxpath.AppState::getY()(),
			minWidth: 120,
			minHeight: 70,
			resizeable: false,
			userData: {type: type}
		});
		
		if (typeName !== 'START') {
			shape.createInputPort();
			shape.setDeleteable(true);
		} else {
			shape.setDeleteable(false);
		}

		var connections = state.@com.sh.multitone.shared.voxpath.AppState::getAllConnectionSize()();
		for (var i = 0; i < connections; i++) {
			var entry = state.@com.sh.multitone.shared.voxpath.AppState::getEntry(I)(i);
			shape.createNamedOutputPort(entry.@java.util.Map.Entry::getKey()());
		}  
		return shape;
	}-*/;

	public final native int getX() /*-{ return parseInt(this.getX()); }-*/;
	public final native int getY() /*-{ return parseInt(this.getY()); }-*/;
	public final native int getWidth() /*-{ return parseInt(this.getWidth()); }-*/;
	public final native int getHeight() /*-{ return parseInt(this.getHeight()); }-*/;
	public final native String getType() /*-{ return this.getUserData().type; }-*/;
	public final native String getLabel() /*-{ return this.getLabel(); }-*/;
	public final native int getOutputPortsCount() /*-{ return this.getOutputPorts().getSize(); }-*/;
	
	public final native JsArrayString getConnections() /*-{
		var connections = [];
		for (var p = 0; p < this.getPorts().getSize(); p++) {
			var port = this.getPorts().get(p);
			if (port instanceof $wnd.draw2d.OutputPort) {
				if (port.getConnections().getSize() == 1) {
					var con = port.getConnections().get(0);
					var input = (con.getSource() instanceof $wnd.draw2d.InputPort) ? con.getSource() : con.getTarget();
					connections.push(input.getParent().getLabel());
				} else {
					connections.push(null);
				}
			}
		}
		return connections;
	}-*/;
	public final native void setLabel(String label) /*-{ this.setLabel(label); }-*/;
	public final native void addNamedPort(String text) /*-{ this.createNamedOutputPort(text); }-*/;
	public final native JavaScriptObject getPort(int index) /*-{ return this.getOutputPort(index); }-*/;
	public final native void removePort(JavaScriptObject port) /*-{ this.removePort(port); }-*/;
	public final native void setNamedPortText(int index, String text) /*-{ this.getOutputPort(index).setTooltipText(text); }-*/;
	public final native void layoutPorts() /*-{ this.layoutPorts(); }-*/;
}
