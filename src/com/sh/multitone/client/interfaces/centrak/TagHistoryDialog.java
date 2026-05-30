package com.sh.multitone.client.interfaces.centrak;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import com.extjs.gxt.ui.client.Style.HorizontalAlignment;
import com.extjs.gxt.ui.client.Style.SelectionMode;
import com.extjs.gxt.ui.client.Style.SortDir;
import com.extjs.gxt.ui.client.data.BaseFilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.BaseNumericFilterConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoadConfig;
import com.extjs.gxt.ui.client.data.BasePagingLoader;
import com.extjs.gxt.ui.client.data.FilterPagingLoadConfig;
import com.extjs.gxt.ui.client.data.ListLoadResult;
import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadResult;
import com.extjs.gxt.ui.client.data.PagingLoader;
import com.extjs.gxt.ui.client.data.RpcProxy;
import com.extjs.gxt.ui.client.event.ButtonEvent;
import com.extjs.gxt.ui.client.event.Listener;
import com.extjs.gxt.ui.client.event.MessageBoxEvent;
import com.extjs.gxt.ui.client.event.SelectionListener;
import com.extjs.gxt.ui.client.store.ListStore;
import com.extjs.gxt.ui.client.widget.ContentPanel;
import com.extjs.gxt.ui.client.widget.Dialog;
import com.extjs.gxt.ui.client.widget.MessageBox;
import com.extjs.gxt.ui.client.widget.button.Button;
import com.extjs.gxt.ui.client.widget.grid.CheckColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnConfig;
import com.extjs.gxt.ui.client.widget.grid.ColumnData;
import com.extjs.gxt.ui.client.widget.grid.ColumnModel;
import com.extjs.gxt.ui.client.widget.grid.Grid;
import com.extjs.gxt.ui.client.widget.grid.GridCellRenderer;
import com.extjs.gxt.ui.client.widget.grid.filters.GridFilters;
import com.extjs.gxt.ui.client.widget.grid.filters.NumericFilter;
import com.extjs.gxt.ui.client.widget.layout.FitLayout;
import com.google.gwt.user.client.rpc.AsyncCallback;
import com.sh.multitone.client.Multitone;
import com.sh.multitone.client.PagingToolBarEx;
import com.sh.multitone.client.Tools;
import com.sh.multitone.shared.CentrakTag;

public class TagHistoryDialog extends Dialog {		
	public TagHistoryDialog(final boolean enableCheckout, final CentrakTag tag) {
		RpcProxy<ListLoadResult<ModelData>> proxy = new RpcProxy<ListLoadResult<ModelData>>() {
			@Override
			public void load(Object loadConfig, final AsyncCallback<ListLoadResult<ModelData>> callback) {
				Multitone.svc.getCentrakTrackingReport((FilterPagingLoadConfig) loadConfig, new AsyncCallback<PagingLoadResult<ModelData>>() {
					@Override
					public void onFailure(Throwable caught) {
						Tools.handleException("Registro de tags", caught);
						callback.onFailure(caught);
					}

					@Override
					public void onSuccess(PagingLoadResult<ModelData> result) {
						callback.onSuccess(result);
					}

				});
			}
		};

		final PagingLoader<PagingLoadResult<ModelData>> loader = new BasePagingLoader<PagingLoadResult<ModelData>>(proxy) {
			@Override
			protected Object newLoadConfig() {
				BasePagingLoadConfig config = new BaseFilterPagingLoadConfig();
				return config;
			}			
		};
		loader.setRemoteSort(true);
		loader.setSortField("t0");
		loader.setSortDir(SortDir.DESC);

		final ListStore<ModelData> store = new ListStore<ModelData>(loader);

		GridCellRenderer<ModelData> renderer = new GridCellRenderer<ModelData>() {
			@Override
			public Object render(ModelData model, String property,
					ColumnData config, int rowIndex, int colIndex,
					ListStore<ModelData> store, Grid<ModelData> grid) {

				if (property.equals("t0") || property.equals("t1")) {
					return model.get(property + "_date");
				} else if (property.equals("duration")) {
					return Tools.formatElapsedTime((Long) model.get(property));
				} else if (property.equals("id_wing")) {
					return model.get("wing");
				} else if (property.equals("id_building")) {
					return model.get("building");
				} else if (property.equals("setup_start")) {
					return model.get("surgery_date");
				}
				return null;
			}
		};

		GridFilters filters = new GridFilters();
		filters.getMessages().setFilterText("Filtro");
		filters.setLocal(false);  

		List<ColumnConfig> configs = new ArrayList<ColumnConfig>();
		
		ColumnConfig column = new ColumnConfig("id_centrak_tag_tracking", "ID", 50);
		column.setHidden(true);
		configs.add(column);
		filters.addFilter(Tools.createNumericFilter("id_centrak_tag_tracking"));

		column = new ColumnConfig("id_centrak_tag", "ID Tag", 50);
		column.setHidden(true);
		configs.add(column);		
		final NumericFilter centrakTagIdFilter = Tools.createNumericFilter("id_centrak_tag");	
		centrakTagIdFilter.setValue(Arrays.asList(new BaseNumericFilterConfig("numeric", "eq", (int) tag.getCentrakTagId())));						
		filters.addFilter(centrakTagIdFilter);
		
		column = new ColumnConfig("id_building", "Unidade", 50);
		column.setRenderer(renderer);
		configs.add(column);		

		column = new ColumnConfig("id_wing", "Ala", 80);
		column.setRenderer(renderer);
		configs.add(column);

		column = new ColumnConfig("room", "Quarto", 80);
		configs.add(column);
//		filters.addFilter(Tools.createStringFilter("room"));
		
		column = new ColumnConfig("bed", "Leito", 80);
		configs.add(column);
//		filters.addFilter(Tools.createStringFilter("bed"));

		column = new ColumnConfig("t0", "Entrada", 120);
		column.setRenderer(renderer);
		configs.add(column);
		filters.addFilter(Tools.createDateFilter("t0"));

		column = new ColumnConfig("t1", "Saída", 120);
		column.setRenderer(renderer);
		column.setHidden(true);
		configs.add(column);
//		filters.addFilter(Tools.createDateFilter("t1"));

		column = new ColumnConfig("duration", "Duração", 80);
		column.setRenderer(renderer);
		configs.add(column);
//		filters.addFilter(Tools.createNumericFilter("duration"));
	
		column = new CheckColumnConfig("checkout", "Checkout", 60);
		column.setAlignment(HorizontalAlignment.CENTER);
		configs.add(column);
		
		ColumnModel cm = new ColumnModel(configs);

		final Grid<ModelData> grid = new Grid<ModelData>(store, cm);
		grid.disableTextSelection(false);
		grid.getView().setEmptyText("Não há dados a exibir");
		grid.getView().setForceFit(true);
		grid.addPlugin(filters);
		grid.setBorders(true);
		grid.setStripeRows(true);
		grid.setColumnLines(true);
//		grid.setAutoExpandMax(1920);
//		grid.setAutoExpandColumn("cancel_reason");		
		grid.setColumnReordering(true);
		
		grid.getSelectionModel().setSelectionMode(SelectionMode.SINGLE);

		ContentPanel cp = new ContentPanel();
		cp.setBodyBorder(true);
		cp.setFrame(true);
		cp.setHeaderVisible(false);
		cp.setButtonAlign(HorizontalAlignment.CENTER);
		cp.setLayout(new FitLayout());
		cp.add(grid);		

		Tools.adjustGridColumns(grid, cp);

		final PagingToolBarEx toolBar = new PagingToolBarEx(grid);
		toolBar.setClearFilterVisible(false);
		toolBar.bind(loader);
		cp.setBottomComponent(toolBar);
		
		setHeadingHtml("[" + tag.getTag() + "] - " + tag.getData());
		setHideOnButtonClick(false);
		setButtonAlign(HorizontalAlignment.CENTER);
		setButtons(Dialog.CLOSE);
		final Button closeButton = getButtonById(Dialog.CLOSE);
		final Button checkoutButton = new Button("Desassociar");
		SelectionListener<ButtonEvent> listener = new SelectionListener<ButtonEvent>() {
			@Override
			public void componentSelected(ButtonEvent be) {
				if (be.getSource() == closeButton) {
					hide();
					return;
				}
				MessageBox.confirm("Checkout", "Realizar baixa da tag " + tag.getTag(), new Listener<MessageBoxEvent>() {		
					@Override
					public void handleEvent(MessageBoxEvent be) {
						if (be.getButtonClicked().getItemId().equals(Dialog.NO)) return;
						Multitone.svc.checkoutTag(tag.getTag(), null, new AsyncCallback<String>() {
							@Override
							public void onFailure(Throwable caught) {
								Tools.handleException("Falha ao desassociar tag", caught);
							}

							@Override
							public void onSuccess(String result) {
								hide();
							}
						});
					}
				});				
			}			
		};
		closeButton.addSelectionListener(listener);
		checkoutButton.addSelectionListener(listener);		
		if (enableCheckout) addButton(checkoutButton);
		setModal(true);
		setLayout(new FitLayout());
		setSize(580, 580);
		add(cp);
		
		BaseFilterPagingLoadConfig config = new BaseFilterPagingLoadConfig();
		config.setFilterConfigs(filters.buildQuery(filters.getFilterData()));
		loader.load(config);		
	}	
}