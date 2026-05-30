package com.sh.multitone.client.admin;

import java.util.ArrayList;
import java.util.List;

import com.extjs.gxt.ui.client.data.BaseListLoader;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ListLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.BaseEvent;
import com.extjs.gxt.ui.client.event.Events;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.RowNumberer;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.Timer;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.User;

public class SessionsGrid extends ContentPanel {
	private static final int REFRESH_TIME = 2000;
	private Timer timer;
	private boolean active;
	private ListLoader<ListLoadResult<User>> loader;
	
	public SessionsGrid() {
		setHeaderVisible(false);
		setBodyBorder(true);
		setFrame(true);
		setLayout(new FitLayout());
		
		RpcProxy<ListLoadResult<User>> proxy = new RpcProxy<ListLoadResult<User>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<User>> callback) {
				Multitone.svc.getSessions(new AsyncCallback<ListLoadResult<User>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Sessões", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(ListLoadResult<User> result) {
						callback.onSuccess(result);
						if (timer != null && active) timer.schedule(REFRESH_TIME);
					}

				});
			}
		};

		GridCellRenderer<User> renderer  = new GridCellRenderer<User>() {
			@Override
			public Object render(User model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<User> store, Grid<User> grid) {
				if (property.equals("id_user_rights")) {
					return model.getUserRights().getDesc();
				} else if (property.equals("elapsed")) {
					return Tools.formatElapsedTime(model.getElapsed()/1000);
				}
				return null;
			}
		};

		loader = new BaseListLoader<ListLoadResult<User>>(proxy);
		loader.setRemoteSort(false);

		final ListStore<User> store = new ListStore<User>(loader);
		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		RowNumberer rows = new RowNumberer();
		configs.add(rows);
		
		ColumnConfig column = new ColumnConfig("login", "Login", 150);
		configs.add(column);
		
		column = new ColumnConfig("name", "Nome", 150);
		configs.add(column);
				
		column = new ColumnConfig("id_user_rights", "Direitos", 150);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("elapsed", "Tempo", 100);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("remote_addr", "Endereço", 100);
		configs.add(column);

		column = new ColumnConfig("user_agent", "UA", 250);
		configs.add(column);

		ColumnModel cm = new ColumnModel(configs);

		Grid<User> grid = new Grid<User>(store, cm);
		grid.addPlugin(rows);
		grid.disableTextSelection(false);
//		grid.getView().setForceFit(true);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
		grid.setAutoExpandMax(1920);
		grid.setAutoExpandColumn("user_agent");		
		Tools.disallowHideColumns(grid);		
		add(grid);
		
		timer = new Timer() {			
			@Override
			public void run() {
				loader.load();
			}
		};
		
		addListener(Events.Detach, new Listener<BaseEvent>() {
			@Override
			public void handleEvent(BaseEvent be) {
				if (timer != null) {
					timer.cancel();
					timer = null;
				}
			}
		});
	}
	public void setActive(boolean active) { 
		this.active = active;
		if (timer == null) return;
		if (active) {
			loader.load();
		} else {
			timer.cancel();
		}
	}
}
