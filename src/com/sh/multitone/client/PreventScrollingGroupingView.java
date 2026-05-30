package com.sh.multitone.client;

import java.util.Map;

import com.extjs.gxt.ui.client.data.ModelData;
import com.extjs.gxt.ui.client.data.PagingLoadConfig;
import com.extjs.gxt.ui.client.store.StoreEvent;
import com.extjs.gxt.ui.client.util.Point;
import com.extjs.gxt.ui.client.widget.grid.GroupingView;

public class PreventScrollingGroupingView extends GroupingView {
	private Point ss;
	@Override
	protected void onClear(StoreEvent<ModelData> se) {
		preventScrollToTopOnRefresh = true;
		ss = getScrollState();
		refresh(true);
	}

	@Override  
	protected void onDataChanged(StoreEvent<ModelData> se) {
		preventScrollToTopOnRefresh = true;
		refresh(true);
		restoreScroll(ss);
		if (grid != null && grid.isLoadMask()) {
			if (grid.isEnabled()) {
				grid.unmask();
			} else {
				grid.mask();
			}
		}

		if (grid != null && grid.isStateful() && ds != null && ds.getLoadConfig() != null
				&& ds.getLoadConfig() instanceof PagingLoadConfig) {
			PagingLoadConfig config = (PagingLoadConfig) ds.getLoadConfig();
			Map<String, Object> state = grid.getState();
			state.put("offset", config.getOffset());
			state.put("limit", config.getLimit());
			grid.saveState();
		}
	}

	@Override
	protected void restoreScroll(Point state) {
		if (state.x < scroller.getWidth()) {
			scroller.setScrollLeft(state.x);
		}
		if (state.y < scroller.getHeight()) {
			scroller.setScrollTop(state.y);
		}
	}
}
