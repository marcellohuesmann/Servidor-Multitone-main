package com.sh.multitone.client;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Map;

import com.extjs.gxt.ui.client.data.BaseListFilterConfig;
import com.extjs.gxt.ui.client.data.FilterConfig;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.SortInfo;
import com.extjs.gxt.ui.client.event.BoxComponentEvent;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.ColumnModelEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.GridEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MenuEvent;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.util.Util;
import com.extjs.gxt.ui.client.widget.Component;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.form.CheckBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox;
import com.extjs.gxt.ui.client.widget.form.ComboBox.TriggerAction;
import com.extjs.gxt.ui.client.widget.form.Field;
import com.extjs.gxt.ui.client.widget.form.NumberField;
import com.extjs.gxt.ui.client.widget.form.NumberPropertyEditor;
import com.extjs.gxt.ui.client.widget.form.SimpleComboBox;
import com.extjs.gxt.ui.client.widget.form.SpinnerField;
import com.extjs.gxt.ui.client.widget.form.TextArea;
import com.extjs.gxt.ui.client.widget.form.TextField;
import com.extjs.gxt.ui.client.widget.form.Validator;
import com.extjs.gxt.ui.client.widget.grid.CellEditor;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.BooleanFilter.BooleanFilterMessages;
import com.extjs.gxt.ui.client.widget.grid.filters.DateFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.DateFilter.DateFilterMessages;
import com.extjs.gxt.ui.client.widget.grid.filters.Filter;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.ListFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter.NumericFilterMessages;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter;
import com.extjs.gxt.ui.client.widget.grid.filters.StringFilter.StringFilterMessages;
import com.extjs.gxt.ui.client.widget.menu.Menu;
import com.extjs.gxt.ui.client.widget.menu.MenuItem;
import com.google.gwt.core.client.GWT;
import com.google.gwt.core.client.Scheduler;
import com.google.gwt.core.client.Scheduler.ScheduledCommand;
import com.google.gwt.dom.client.Element;
import com.google.gwt.i18n.client.DateTimeFormat;
import com.google.gwt.i18n.client.NumberFormat;
import com.google.gwt.regexp.shared.MatchResult;
import com.google.gwt.regexp.shared.RegExp;
import com.google.gwt.user.client.Cookies;
import com.google.gwt.user.client.Window;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.shared.DateInterval;
import com.sh.multitone.shared.ExportSettings.ExportFormat;
import com.sh.multitone.shared.ExportSettings.ExportTypes;
import com.sh.multitone.shared.GridColumns;
import com.sh.multitone.shared.GridSettings;
import com.sh.multitone.shared.KeyValueModel;
import com.sh.multitone.shared.Preferences;
import com.sh.multitone.shared.TreeFolder;

public class Tools {

	public static native String calculaDigitoMod11(String dado, int numDig, int limMult, boolean x10) /*-{		  
//		console.log(calculaDigitoMod11("13725",1, 9, true));
		var mult, soma, i, n, dig;		    
		if(!x10) numDig = 1;
		for(n=1; n<=numDig; n++){
			soma = 0;
		    mult = 2;
		    for(i=dado.length-1; i>=0; i--) {
				soma += (mult * parseInt(dado.charAt(i)));
				if(++mult > limMult) mult = 2;
			}
			if(x10) {
				dig = ((soma * 10) % 11) % 10;
			} else {
				dig = soma % 11;
				if(dig == 10) dig = "X";
    		}
			dado += (dig);
  		}
  		return dado.substr(dado.length-numDig, numDig);
	}-*/;
		  
	public static native String md5(String string) /*-{
    function RotateLeft(lValue, iShiftBits) {
    return (lValue<<iShiftBits) | (lValue>>>(32-iShiftBits));
    }

    function AddUnsigned(lX,lY) {
    var lX4,lY4,lX8,lY8,lResult;
    lX8 = (lX & 0x80000000);
    lY8 = (lY & 0x80000000);
    lX4 = (lX & 0x40000000);
    lY4 = (lY & 0x40000000);
    lResult = (lX & 0x3FFFFFFF)+(lY & 0x3FFFFFFF);
    if (lX4 & lY4) {
    return (lResult ^ 0x80000000 ^ lX8 ^ lY8);
    }
    if (lX4 | lY4) {
    if (lResult & 0x40000000) {
    return (lResult ^ 0xC0000000 ^ lX8 ^ lY8);
    } else {
    return (lResult ^ 0x40000000 ^ lX8 ^ lY8);
    }
    } else {
    return (lResult ^ lX8 ^ lY8);
    }
    }

    function F(x,y,z) { return (x & y) | ((~x) & z); }
    function G(x,y,z) { return (x & z) | (y & (~z)); }
    function H(x,y,z) { return (x ^ y ^ z); }
    function I(x,y,z) { return (y ^ (x | (~z))); }

    function FF(a,b,c,d,x,s,ac) {
    a = AddUnsigned(a, AddUnsigned(AddUnsigned(F(b, c, d), x), ac));
    return AddUnsigned(RotateLeft(a, s), b);
    };

    function GG(a,b,c,d,x,s,ac) {
    a = AddUnsigned(a, AddUnsigned(AddUnsigned(G(b, c, d), x), ac));
    return AddUnsigned(RotateLeft(a, s), b);
    };

    function HH(a,b,c,d,x,s,ac) {
    a = AddUnsigned(a, AddUnsigned(AddUnsigned(H(b, c, d), x), ac));
    return AddUnsigned(RotateLeft(a, s), b);
    };

    function II(a,b,c,d,x,s,ac) {
    a = AddUnsigned(a, AddUnsigned(AddUnsigned(I(b, c, d), x), ac));
    return AddUnsigned(RotateLeft(a, s), b);
    };

    function ConvertToWordArray(string) {
    var lWordCount;
    var lMessageLength = string.length;
    var lNumberOfWords_temp1=lMessageLength + 8;
    var lNumberOfWords_temp2=(lNumberOfWords_temp1-(lNumberOfWords_temp1
% 64))/64;
    var lNumberOfWords = (lNumberOfWords_temp2+1)*16;
    var lWordArray=Array(lNumberOfWords-1);
    var lBytePosition = 0;
    var lByteCount = 0;
    while ( lByteCount < lMessageLength ) {
    lWordCount = (lByteCount-(lByteCount % 4))/4;
    lBytePosition = (lByteCount % 4)*8;
    lWordArray[lWordCount] = (lWordArray[lWordCount] |
(string.charCodeAt(lByteCount)<<lBytePosition));
    lByteCount++;
    }
    lWordCount = (lByteCount-(lByteCount % 4))/4;
    lBytePosition = (lByteCount % 4)*8;
    lWordArray[lWordCount] = lWordArray[lWordCount] |
(0x80<<lBytePosition);
    lWordArray[lNumberOfWords-2] = lMessageLength<<3;
    lWordArray[lNumberOfWords-1] = lMessageLength>>>29;
    return lWordArray;
    };

    function WordToHex(lValue) {
    var WordToHexValue="",WordToHexValue_temp="",lByte,lCount;
    for (lCount = 0;lCount<=3;lCount++) {
    lByte = (lValue>>>(lCount*8)) & 255;
    WordToHexValue_temp = "0" + lByte.toString(16);
    WordToHexValue = WordToHexValue +
WordToHexValue_temp.substr(WordToHexValue_temp.length-2,2);
    }
    return WordToHexValue;
    };

    function Utf8Encode(string) {
    string = string.replace(/\r\n/g,"\n");
    var utftext = "";

    for (var n = 0; n < string.length; n++) {

    var c = string.charCodeAt(n);

    if (c < 128) {
    utftext += String.fromCharCode(c);
    }
    else if((c > 127) && (c < 2048)) {
    utftext += String.fromCharCode((c >> 6) | 192);
    utftext += String.fromCharCode((c & 63) | 128);
    }
    else {
    utftext += String.fromCharCode((c >> 12) | 224);
    utftext += String.fromCharCode(((c >> 6) & 63) | 128);
    utftext += String.fromCharCode((c & 63) | 128);
    }

    }

    return utftext;
    };

    var x=Array();
    var k,AA,BB,CC,DD,a,b,c,d;
    var S11=7, S12=12, S13=17, S14=22;
    var S21=5, S22=9 , S23=14, S24=20;
    var S31=4, S32=11, S33=16, S34=23;
    var S41=6, S42=10, S43=15, S44=21;

    string = Utf8Encode(string);

    x = ConvertToWordArray(string);

    a = 0x67452301; b = 0xEFCDAB89; c = 0x98BADCFE; d = 0x10325476;

    for (k=0;k<x.length;k+=16) {
    AA=a; BB=b; CC=c; DD=d;
    a=FF(a,b,c,d,x[k+0], S11,0xD76AA478);
    d=FF(d,a,b,c,x[k+1], S12,0xE8C7B756);
    c=FF(c,d,a,b,x[k+2], S13,0x242070DB);
    b=FF(b,c,d,a,x[k+3], S14,0xC1BDCEEE);
    a=FF(a,b,c,d,x[k+4], S11,0xF57C0FAF);
    d=FF(d,a,b,c,x[k+5], S12,0x4787C62A);
    c=FF(c,d,a,b,x[k+6], S13,0xA8304613);
    b=FF(b,c,d,a,x[k+7], S14,0xFD469501);
    a=FF(a,b,c,d,x[k+8], S11,0x698098D8);
    d=FF(d,a,b,c,x[k+9], S12,0x8B44F7AF);
    c=FF(c,d,a,b,x[k+10],S13,0xFFFF5BB1);
    b=FF(b,c,d,a,x[k+11],S14,0x895CD7BE);
    a=FF(a,b,c,d,x[k+12],S11,0x6B901122);
    d=FF(d,a,b,c,x[k+13],S12,0xFD987193);
    c=FF(c,d,a,b,x[k+14],S13,0xA679438E);
    b=FF(b,c,d,a,x[k+15],S14,0x49B40821);
    a=GG(a,b,c,d,x[k+1], S21,0xF61E2562);
    d=GG(d,a,b,c,x[k+6], S22,0xC040B340);
    c=GG(c,d,a,b,x[k+11],S23,0x265E5A51);
    b=GG(b,c,d,a,x[k+0], S24,0xE9B6C7AA);
    a=GG(a,b,c,d,x[k+5], S21,0xD62F105D);
    d=GG(d,a,b,c,x[k+10],S22,0x2441453);
    c=GG(c,d,a,b,x[k+15],S23,0xD8A1E681);
    b=GG(b,c,d,a,x[k+4], S24,0xE7D3FBC8);
    a=GG(a,b,c,d,x[k+9], S21,0x21E1CDE6);
    d=GG(d,a,b,c,x[k+14],S22,0xC33707D6);
    c=GG(c,d,a,b,x[k+3], S23,0xF4D50D87);
    b=GG(b,c,d,a,x[k+8], S24,0x455A14ED);
    a=GG(a,b,c,d,x[k+13],S21,0xA9E3E905);
    d=GG(d,a,b,c,x[k+2], S22,0xFCEFA3F8);
    c=GG(c,d,a,b,x[k+7], S23,0x676F02D9);
    b=GG(b,c,d,a,x[k+12],S24,0x8D2A4C8A);
    a=HH(a,b,c,d,x[k+5], S31,0xFFFA3942);
    d=HH(d,a,b,c,x[k+8], S32,0x8771F681);
    c=HH(c,d,a,b,x[k+11],S33,0x6D9D6122);
    b=HH(b,c,d,a,x[k+14],S34,0xFDE5380C);
    a=HH(a,b,c,d,x[k+1], S31,0xA4BEEA44);
    d=HH(d,a,b,c,x[k+4], S32,0x4BDECFA9);
    c=HH(c,d,a,b,x[k+7], S33,0xF6BB4B60);
    b=HH(b,c,d,a,x[k+10],S34,0xBEBFBC70);
    a=HH(a,b,c,d,x[k+13],S31,0x289B7EC6);
    d=HH(d,a,b,c,x[k+0], S32,0xEAA127FA);
    c=HH(c,d,a,b,x[k+3], S33,0xD4EF3085);
    b=HH(b,c,d,a,x[k+6], S34,0x4881D05);
    a=HH(a,b,c,d,x[k+9], S31,0xD9D4D039);
    d=HH(d,a,b,c,x[k+12],S32,0xE6DB99E5);
    c=HH(c,d,a,b,x[k+15],S33,0x1FA27CF8);
    b=HH(b,c,d,a,x[k+2], S34,0xC4AC5665);
    a=II(a,b,c,d,x[k+0], S41,0xF4292244);
    d=II(d,a,b,c,x[k+7], S42,0x432AFF97);
    c=II(c,d,a,b,x[k+14],S43,0xAB9423A7);
    b=II(b,c,d,a,x[k+5], S44,0xFC93A039);
    a=II(a,b,c,d,x[k+12],S41,0x655B59C3);
    d=II(d,a,b,c,x[k+3], S42,0x8F0CCC92);
    c=II(c,d,a,b,x[k+10],S43,0xFFEFF47D);
    b=II(b,c,d,a,x[k+1], S44,0x85845DD1);
    a=II(a,b,c,d,x[k+8], S41,0x6FA87E4F);
    d=II(d,a,b,c,x[k+15],S42,0xFE2CE6E0);
    c=II(c,d,a,b,x[k+6], S43,0xA3014314);
    b=II(b,c,d,a,x[k+13],S44,0x4E0811A1);
    a=II(a,b,c,d,x[k+4], S41,0xF7537E82);
    d=II(d,a,b,c,x[k+11],S42,0xBD3AF235);
    c=II(c,d,a,b,x[k+2], S43,0x2AD7D2BB);
    b=II(b,c,d,a,x[k+9], S44,0xEB86D391);
    a=AddUnsigned(a,AA);
    b=AddUnsigned(b,BB);
    c=AddUnsigned(c,CC);
    d=AddUnsigned(d,DD);
    }

    var temp = WordToHex(a)+WordToHex(b)+WordToHex(c)+WordToHex(d);

    return temp.toUpperCase();
    }-*/;

	public static String[] getColors() {
		String [] colors = {
				"#e6194b",
				"#3cb44b",
				"#ffe119",
				"#0082c8",
				"#f58231",
				"#911eb4",
				"#46f0f0",
				"#f032e6",
				"#d2f53c",
				"#fabebe",
				"#008080",
				"#e6beff", 
				"#aa6e28",
				"#fffac8",
				"#800000",
				"#aaffc3",
				"#808000",
				"#ffd8b1",
				"#000080",
				"#808080",
				"#ffffff",
				"#000000"
		};
		return colors;
	}

	public static MessageBox handleException(String source, Throwable caught) {
		String message = caught.getMessage();
		if (message == null) message = "[Mensagem de erro indisponível]";
		GWT.log(message);
		if (message.startsWith("security/")) {
			MessageBox.alert(source, "Sessão expirada", new Listener<MessageBoxEvent>() {					
				@Override
				public void handleEvent(MessageBoxEvent be) {
					Multitone.logout();
				}
			});
			return null;
		}
		else {
			return MessageBox.alert(source, message, null);			
		}
	}

	public static String handleExceptionSilent(String source, Throwable caught) {
		String message = caught.getMessage();
		GWT.log(message);
		if (message.startsWith("fatal/")) {
			MessageBox.alert(source, message, null);
		}
		else if (message.startsWith("security/")) {
			MessageBox.alert(source, message, new Listener<MessageBoxEvent>() {					
				@Override
				public void handleEvent(MessageBoxEvent be) {
					Multitone.logout();
				}
			});
		}
		else {
			return message;
		}

		return null;
	}

	public static ColumnConfig createComboEditorColumn(final String idField, String label, int width, final boolean allowBlank, final ListStore<KeyValueModel> cboStore) {
		ColumnConfig column = new ColumnConfig(idField, label, width);
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				Integer id = model.get(idField);
				if (allowBlank && id == null) return "";
				KeyValueModel m = cboStore.findModel("id", id);
				if (m == null) return null;
				return m.getValue();
			}
		});
		ComboBox<KeyValueModel> comboBox = new ComboBox<KeyValueModel>();  
		comboBox.setForceSelection(true);  
		comboBox.setAllowBlank(allowBlank);
		comboBox.setTriggerAction(TriggerAction.ALL);  
		comboBox.setStore(cboStore);
		comboBox.setDisplayField("value");

		CellEditor comboEditor = new CellEditor(comboBox) {  
			@Override  
			public Object preProcessValue(Object value) {  
				if (value == null && !allowBlank) return null;
				return cboStore.findModel("id", (Integer) value);
			}  
			@Override  
			public Object postProcessValue(Object value) {
				if (value == null) return null;
				return ((KeyValueModel) value).getKey();				
			}  
		};
		column.setEditor(comboEditor);		
		return column;
	}

	public static ColumnConfig createTimeEditorColumn(final String id, String label, int width, final boolean allowBlank) {
		final TimeField time = Tools.createTimeField(null, null, allowBlank);
		ColumnConfig column = new ColumnConfig(id, label, width);
		column.setRenderer(new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property, ColumnData config, int rowIndex, int colIndex, ListStore<ModelData> store, Grid<ModelData> grid) {
				Integer secs = model.get(id);
				if (secs == null) return "";
				return Tools.formatElapsedTime((long) secs);
			}
		});

		CellEditor editor = new CellEditor(time) {  
			@Override  
			public Object preProcessValue(Object value) {
				if (value == null) return null;
				int secs = (int) value;
				return Tools.formatElapsedTime((long) secs);
			}  
			@Override  
			public Object postProcessValue(Object value) {
				if (value == null) return null;
				return time.getSeconds();
			}  
		};
		column.setEditor(editor);		
		return column;
	}
	public static void setGridColumnEnabled(Grid<?> grid, boolean enabled) {
		for (int i = 0; i < grid.getColumnModel().getColumnCount(); i++) {
			ColumnConfig cc = grid.getColumnModel().getColumn(i);
			if (cc.getId().equals("checker"))
				continue;
			cc.setMenuDisabled(!enabled);
			cc.setSortable(enabled);
		}		
	}

	public static void disallowHideColumns(Grid<?> grid) {
		grid.addListener(Events.HeaderContextMenu, new Listener<GridEvent<ModelData>>() {
			@Override
			public void handleEvent(GridEvent<ModelData> be) {
				for (Component menuItem : be.getMenu().getItems()) {
					String text = ((MenuItem) menuItem).getHtml();
					if (((MenuItem) menuItem).getSubMenu() != null && (text.equals("Colunas"))) {
						menuItem.setVisible(false);
						break;
					}
				}
			}			
		});		
	}

	public static String formatElapsedTime(Long t) {
		if (t == null)
			return "";

		if (t < 0)
			t = (long) 0;

		long h = t/3600;
		long m = (t%3600)/60;
		long s = (t%60);
		NumberFormat fmt = NumberFormat.getFormat("00");
		return (h>0 ? h + ":" : "") + fmt.format(m) + ":" + fmt.format(s);		
	}

	public static String getContrastColor(String background) {
		double R, G, B, L;

		RegExp re = RegExp.compile("^#?([0-9A-Fa-f]{2})([0-9A-Fa-f]{2})([0-9A-Fa-f]{2})$");
		MatchResult matcher = re.exec(background);
		if (matcher == null)
			return "#000000";
		R = Integer.parseInt(matcher.getGroup(1), 16 );
		G = Integer.parseInt(matcher.getGroup(2), 16 );
		B = Integer.parseInt(matcher.getGroup(3), 16 );

		double C[] = {R/255, G/255, B/255};

		for ( int i = 0; i < C.length; ++i ) {
			if ( C[i] <= 0.03928f ) {
				C[i] = C[i] / 12.92f;
			} else {
				C[i] = Math.pow( ( C[i] + 0.055f ) / 1.055f, 2.4f);

			}
		}

		L = 0.2126f * C[0] + 0.7152f * C[1] + 0.0722f * C[2];

		if ( L > 0.179f ) {
			return "#000000";
		} else {
			return "#FFFFFF";
		}		
	}

	public static ListFilter createKeyValueStoreFilter(String id, String[] array) {
		ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		int i = 0;
		for (String s : array) {
			store.add(new KeyValueModel(i++, s));
		}
		ListFilter lf = new ListFilter(id, store);
		lf.setDisplayProperty("value");
		return lf;
	}

	public static ListFilter createKeyValueStoreFilter(String id, final ListStore<KeyValueModel> store) {
		final ListFilter lf = new ListFilter(id, store) {
			@SuppressWarnings("unchecked")
			@Override
			public List<FilterConfig> getSerialArgs() {
				List<Integer> ids = new ArrayList<Integer>();
				List<String> values = (List<String>) getValue();
				for (String v : values) {
					KeyValueModel kv = store.findModel("value", v);
					if (kv != null) ids.add(kv.getKey());
				}

				BaseListFilterConfig config = new BaseListFilterConfig("list", ids);
				return Util.createList(config);
			}
			@SuppressWarnings("unchecked")
			@Override
			public void setValue(Object value) {
				GWT.log("onSetValue");
				List<ModelData> list = new ArrayList<ModelData>();
				for (FilterConfig cfg : (List<FilterConfig>) value) {
					@SuppressWarnings("rawtypes")
					List l = (List) cfg.getValue();
					for (Object o : l) {
						Integer id = Integer.parseInt("" + o);
						ModelData m = store.findModel("id", id);
						if (m == null) continue;
						list.add(m);
					}
				}
				super.setValue(list);
			}
		};
		lf.setDisplayProperty("value");
		return lf;		
	}

	public static StringFilter createStringFilter(String id) {
		StringFilter sf = new StringFilter(id);
		StringFilterMessages sfm = new StringFilterMessages();
		sfm.setEmptyText("Informe o filtro...");
		sf.setMessages(sfm);
		return sf;
	}

	public static DateFilter createDateFilter(String id) {
		DateFilter df = new DateFilterEx(id);
		DateFilterMessages dfm = new DateFilterMessages();
		dfm.setAfterText(">=");
		dfm.setBeforeText("<=");
		dfm.setOnText("=");
		df.setMessages(dfm);
		return df;
	}

	public static NumericFilter createNumericFilter(String id) {
		NumericFilter nf = new NumericFilter(id);
		NumericFilterMessages nfm = new NumericFilterMessages();
		nfm.setEmptyText("Informe o filtro...");
		nf.setMessages(nfm);
		return nf;
	}

	public static BooleanFilter createBooleanFilter(String id) {
		BooleanFilter bf = new BooleanFilter(id);
		BooleanFilterMessages bfm = new BooleanFilterMessages();
		bfm.setNoText("Não");
		bfm.setYesText("Sim");
		bf.setMessages(bfm);
		return bf;
	}

	public static void setupPrintButton(final Button btnPrint, final ListStore<? extends ModelData> store, final ExportTypes export) {
		btnPrint.addSelectionListener(new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent ce) {
				btnPrint.setEnabled(false);
				Multitone.svc.getPdf(store.getLoadConfig(), export, new AsyncCallback<String>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Erro ao gerar PDF " + export.getHeader(), caught);
						btnPrint.setEnabled(true);
					}

					@Override
					public void onSuccess(String result) {
						Window.open(GWT.getModuleBaseURL() + result, "_self", "");
						btnPrint.setEnabled(true);
					}
				});
			}
		});
		// FIXME: REMOVE THIS FEATURE INSTEAD
		btnPrint.setVisible(false);
	}	

	public static void setupExportButton(final Button btnExport, final ListStore<? extends ModelData> store, final ExportTypes export) {		
		Menu exportMenu = new Menu();
		for (final ExportFormat format : ExportFormat.values()) {
			final MenuItem m = new MenuItem(format.toString());
			exportMenu.add(m);
			m.addSelectionListener(new SelectionListener<MenuEvent>() {
				@Override
				public void componentSelected(MenuEvent ce) {
					btnExport.setEnabled(false);
					Multitone.svc.getTsv((FilterPagingLoadConfig) store.getLoadConfig(), export, format, new AsyncCallback<String>() {
						@Override
						public void onFailure(Throwable caught) {
							Tools.handleException("Erro ao gerar " + format + " " + export.getHeader(), caught);
							btnExport.setEnabled(true);
						}

						@Override
						public void onSuccess(String result) {
							Window.open(GWT.getModuleBaseURL() + result, "_self", "");
							btnExport.setEnabled(true);
						}
					});
				}
			});
		}
		btnExport.setMenu(exportMenu);
	}

	public static void adjustGridColumns(final Grid<?> grid, final ContentPanel cp) {
		final ScheduledCommand cmd = new ScheduledCommand() {
			@Override
			public void execute() {
				grid.getView().setForceFit(false);
			}
		};

		grid.getColumnModel().addListener(Events.HiddenChange, new Listener<ColumnModelEvent>() {
			@Override
			public void handleEvent(ColumnModelEvent ce) {
				Scheduler.get().scheduleDeferred(cmd);
			}				
		});

		cp.addListener(Events.Resize, new Listener<BoxComponentEvent>() {
			@Override
			public void handleEvent(BoxComponentEvent be) {
				Scheduler.get().scheduleDeferred(cmd);
			}
		});
	}

	public static TextArea createTextArea(String name, String label, boolean allowBlank) {
		TextArea txtText = new TextArea();
		txtText.setName(name);
		txtText.setAllowBlank(allowBlank);
		txtText.setFieldLabel(label);
		txtText.setMessageTarget("tooltip");
		return txtText;
	}

	public static TextField<String> createTextField(String name, String label, boolean allowBlank, boolean pwd) {
		TextField<String> txt = new TextField<String>();
		if (name != null) txt.setName(name);
		txt.setAutoValidate(true);
		txt.setFieldLabel(label);
		txt.setAllowBlank(allowBlank);
		txt.setPassword(pwd);
		txt.setMessageTarget("tooltip");
		return txt;
	}

	public static TimeField createTimeField(String name, String label, boolean allowBlank) {
		TimeField txt = new TimeField();
		if (name != null) txt.setName(name);
		txt.setAutoValidate(true);
		txt.setFieldLabel(label);
		txt.setAllowBlank(allowBlank);
		txt.setMessageTarget("tooltip");
		return txt;
	}

	public static TextField<String> createRegExpTextField(String name, String label, boolean allowBlank) {
		final TextField<String> txt = createTextField(name, label, allowBlank, false);
		txt.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				try {
					RegExp.compile(txt.getValue());
					return null;
				} catch (Exception e) {
					return "Não é uma expressão regular válida";
				}
			}
		});
		return txt;
	}

	public static NumberField createNumericField(String name, String label, boolean allowBlank, int min, int max) {
		NumberField txtNumeric = new NumberField();
		txtNumeric.setFieldLabel(label);
		if (name != null)
			txtNumeric.setName(name);
		txtNumeric.setAllowBlank(allowBlank);
		txtNumeric.setPropertyEditor(new NumberPropertyEditor(Integer.class));
		txtNumeric.setFormat(NumberFormat.getFormat("#"));
		txtNumeric.setMinValue( min );
		txtNumeric.setMaxValue( max );
		txtNumeric.getMessages().setMinText("Valor mínimo: " + min);
		txtNumeric.getMessages().setMaxText("Valor máximo: " + max);
		txtNumeric.setAutoValidate(true);
		txtNumeric.setMessageTarget("tooltip");
		return txtNumeric;
	}

	public static NumberField createNumericFieldLong(String name, String label, boolean allowBlank, long min, long max) {
		NumberField txtNumeric = new NumberField();
		txtNumeric.setFieldLabel(label);
		if (name != null)
			txtNumeric.setName(name);
		txtNumeric.setAllowBlank(allowBlank);
		txtNumeric.setPropertyEditor(new NumberPropertyEditor(Long.class));
		txtNumeric.setFormat(NumberFormat.getFormat("#"));
		txtNumeric.setMinValue( min );
		txtNumeric.setMaxValue( max );
		txtNumeric.getMessages().setMinText("Valor mínimo: " + min);
		txtNumeric.getMessages().setMaxText("Valor máximo: " + max);
		txtNumeric.setAutoValidate(true);
		txtNumeric.setMessageTarget("tooltip");
		return txtNumeric;
	}

	public static TextField<String> createEmailTextField(String label, String name, boolean allowBlank) {
		TextField<String> txt = createTextField(name, label, allowBlank, false);
		txt.setValidator(new Validator() {			
			@Override
			public String validate(Field<?> field, String value) {
				RegExp regex = RegExp.compile("^[A-Z0-9._%+-]+@[A-Z0-9.-]+\\.[A-Z]{2,6}$", "i");
				for (String s : value.split(",")) {
					MatchResult matcher = regex.exec(s.trim());
					if (matcher == null)
						return "Informe endereços de email válidos delimitados por vírgula";
				}
				return null;
			}
		});
		return txt;				
	}

	public static ComboBox<KeyValueModel> createComboBox(String label, String name, boolean allowBlank, List<KeyValueModel> models) {
		ComboBox<KeyValueModel> cbo = new ComboBox<KeyValueModel>();
		cbo.setFieldLabel(label);
		if (name != null) cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);
		if (models != null) {
			ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
			store.add(models);
			cbo.setStore(store);
		}
		cbo.setDisplayField("value");
		cbo.setMessageTarget("tooltip");
		return cbo;
	}

	public static ComboBox<KeyValueModel> createComboBox(String label, String name, boolean allowBlank, ListStore<KeyValueModel> store) {
		ComboBox<KeyValueModel> cbo = new ComboBox<KeyValueModel>();
		cbo.setFieldLabel(label);
		if (name != null) cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);
		cbo.setStore(store);
		cbo.setDisplayField("value");
		cbo.setMessageTarget("tooltip");
		return cbo;
	}

	public static SimpleComboBox<String> createComboBox(String label, String name, boolean allowBlank) {
		SimpleComboBox<String> cbo = new SimpleComboBox<String>();
		cbo.setFieldLabel(label);
		if (name != null)
			cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);
		cbo.setMessageTarget("tooltip");
		return cbo;
	}

	public static SimpleComboBox<Integer> createComboBox(String label, String name, boolean allowBlank, int min, int max) {
		SimpleComboBox<Integer> cbo = new SimpleComboBox<Integer>();
		cbo.setFieldLabel(label);
		if (name != null)
			cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);
		cbo.setMessageTarget("tooltip");

		for (int i = min; i <= max; i++) cbo.add(i);

		return cbo;
	}

	public static SimpleComboBox<Integer> createIntegerComboBox(String label, String name, boolean allowBlank) {
		SimpleComboBox<Integer> cbo = new SimpleComboBox<Integer>();
		cbo.setFieldLabel(label);
		if (name != null) cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);		
		cbo.setMessageTarget("tooltip");
		return cbo;
	}

	public static SimpleComboBox<String> createStringComboBox(String label, String name, boolean allowBlank) {	
		SimpleComboBox<String> cbo = new SimpleComboBox<String>();
		cbo.setFieldLabel(label);
		if (name != null) cbo.setName(name);
		cbo.setAllowBlank(allowBlank);
		cbo.setTriggerAction(TriggerAction.ALL);
		cbo.setForceSelection(true);
		cbo.setEditable(false);		
		cbo.setMessageTarget("tooltip");
		return cbo;
	}

	public static SpinnerField createSpinnerField(String name, String label, int min, int max, boolean allowBlank) {
		SpinnerField spn = new SpinnerField();
		spn.setIncrement(1);
		spn.getPropertyEditor().setType(Integer.class);
		spn.getPropertyEditor().setFormat(NumberFormat.getFormat("0"));
		spn.setMinValue(min);
		spn.setMaxValue(max);		
		spn.getMessages().setMinText("O valor mínimo para o campo é " + min);
		spn.getMessages().setMaxText("O valor máximo para o campo é " + max);
		spn.setMessageTarget("tooltip");
		spn.setName(name);
		spn.setAllowBlank(allowBlank);
		spn.setFieldLabel(label);
		return spn;
	}

	public static CheckBox createCheckBox(String name, String label) {
		CheckBox chk = new CheckBox();
		chk.setFieldLabel(label);
		chk.setName(name);	
		chk.addStyleName("check-left");
		return chk;
	}

	public static native boolean isValidUrl(String url) /*-{
	    var pattern = /(http|https):\/\/(\w+:{0,1}\w*@)?(\S+)(:[0-9]+)?(\/|\/([\w#!:.?+=&%@!\-\/]))?/;
	    return pattern.test(url);
	}-*/;

	public static String getQueryList(List<Integer> l) {
		String list = l.toString();
		list = list.replace('[', '(');
		list = list.replace(']', ')');
		return list;
	}

	public static List<Integer> getIdListFromString(String list) {
		final List<Integer> idList = new ArrayList<Integer>();
		try {
			String[] ids = list.split(",");
			for (String s : ids) {
				idList.add(Integer.parseInt(s.trim()));
			}
		} catch (Exception e) {
		}
		return idList;
	}	

	public static List<Integer> getIdListFromCookie(String cookieName) {
		String cookie = Cookies.getCookie(cookieName);
		GWT.log("Cookie get " + cookieName + "=" + cookie);
		return getIdListFromString(cookie);
	}	

	@SuppressWarnings("deprecation")
	public static void saveCookie(String cookieName, String cookieData) {
		Date expires = new Date();
		expires.setYear(expires.getYear() + 10);
		expires.setDate(31);
		expires.setMonth(12);					
		Cookies.setCookie(cookieName, cookieData, expires);
		GWT.log("Cookie set " + cookieName + "=" + cookieData);
	}

	public static void saveCookie(String cookieName, List<Integer> cookieData) {
		String cookie = cookieData.toString().replaceAll("\\[|\\]|\\s", "");
		saveCookie(cookieName, cookie);
	}

	public static int getLeafCount(TreeFolder tf) {
		int c = 0;
		if ( ((TreeFolder) tf).isLeaf()) {
			c++;
		} else {
			for (ModelData m : tf.getChildren()) {
				c += getLeafCount((TreeFolder) m);
			}
		}
		return c;
	}

	public static void ensureModelVisible(Grid<?> grid, ModelData m) {
		Element e = grid.getView().getRow(m);
		if (e == null) return;
		int r = grid.getView().findRowIndex(e);
		if (r == -1) return;
		grid.getView().ensureVisible(r, 0, false);		
	}

	public static KeyValueModel findModel(List<KeyValueModel> models, String property, Object value) {
		ListStore<KeyValueModel> store = new ListStore<KeyValueModel>();
		store.add(models);
		return store.findModel(property, value);
	}
	
	public static List<String> buildValueList(ListStore<KeyValueModel> store, List<Integer> ids) {
		List<String> list = new ArrayList<String>();
		for (int id : ids) {
			KeyValueModel kvm = store.findModel("id", id);
			if (kvm == null) continue;
			list.add(kvm.getValue());
		}
		Collections.sort(list);
		return list;
	}

	public static String getInterval(DateInterval interval) {
		if (!interval.isValid()) return "??:??-??:??";
		DateTimeFormat DTF_IN = DateTimeFormat.getFormat("yyyy-MM-dd'T'HH:mm:ss");	 	
		DateTimeFormat DTF_OUT = DateTimeFormat.getFormat("HH:mm");
		return DTF_OUT.format(DTF_IN.parse(interval.getStartDate())) + "-" +
		DTF_OUT.format(DTF_IN.parse(interval.getEndDate()));
	}

	public static SortInfo applyDefaultGridPreset(String gridSettingsName, Grid<ModelData> grid, GridFilters filters) {
		SortInfo si = null;

		GridSettings gs = Multitone.user.getPreferences().getGridSettings(gridSettingsName, Preferences.DEFAULT_PRESET);
		if (gs == null) return null;

		ColumnModel cm = grid.getColumnModel();
		for (GridColumns c : gs.getColumns()) {
			ColumnConfig cc = cm.getColumnById(c.getId());
			if (cc == null) continue;
			cc.setHidden(c.isHidden());
			int oldIndex = cm.getIndexById(c.getId());
			if (oldIndex != c.getIndex()) cm.moveColumn(oldIndex, c.getIndex());						
		}
		grid.getView().refresh(true);

		if (filters != null) {
			filters.clearFilters();		
			Map<String, List<FilterConfig>> map = gs.getFilterConfigsMap();
			for (String field : map.keySet()) {
				Filter filter = filters.getFilter(field);
				if (filter == null) continue;

				if (filter instanceof NumericFilter) {
					filter.setValue(map.get(field));
				} else if (filter instanceof BooleanFilter) {
					filter.setValue(map.get(field).get(0).getValue());
				} else if (filter instanceof StringFilter) {
					filter.setValue(map.get(field).get(0).getValue()); 
				} else if (filter instanceof DateFilterEx) {
					filter.setValue(map.get(field));
				} else if (filter instanceof ListFilter) {
					filter.setValue(map.get(field));
				}
			}
		}

		if (gs.getSortInfo().getSortField() != null) {
			si = new SortInfo(gs.getSortInfo().getSortField(), gs.getSortInfo().getSortDir());
		}

		return si;
	}

	public static void updateDefaultGridPreset(String gridSettingsName, Grid<ModelData> grid, SortInfo si, GridFilters filters) {
		GridSettings gs = Multitone.user.getPreferences().getGridSettings(gridSettingsName, Preferences.DEFAULT_PRESET); 
		gs.getColumns().clear();
		ColumnModel cm = grid.getColumnModel();
		for (int i = 0; i < cm.getColumnCount(); i++) {
			ColumnConfig c = cm.getColumn(i);
			GridColumns gc = new GridColumns();
			gc.setId(c.getDataIndex());
			gc.setHidden(c.isHidden());
			gc.setIndex(i);
			gs.getColumns().add(gc);
		}				
		if (si != null) {
			gs.getSortInfo().setSortDir(si.getSortDir());
			gs.getSortInfo().setSortField(si.getSortField());
		}
		if (filters != null) {
			gs.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
		}
	}
	
	public static String getDateTime(Long time) {
		if (time == null || time == 0) return "";
		DateTimeFormat DTF = DateTimeFormat.getFormat("dd/MM/yyyy HH:mm:ss");
		return DTF.format(new Date(time));
	}	
	
} 