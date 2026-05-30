package com.sh.multitone.server.spectralink.textservice;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.annotations.JSFunction;
import org.mozilla.javascript.annotations.JSGetter;

public class Menu extends ScriptableObject {
	private static final long serialVersionUID = 1L;

	private int page;
	private List<ActionItem> items = new ArrayList<ActionItem>();
	private Map<Integer, List<ActionItem>> computedItems = new LinkedHashMap<Integer, List<ActionItem>>();
	private MenuQuery query;
	private Menu parent;
	private TextService tc;
	public Menu() { }
	public Menu(Object tc, Menu parent, MenuQuery query) {
		this.tc = (TextService) tc;
		this.parent = parent;
		this.query = query;
	}
	@JSGetter
	public TextService getTextCall() {return tc;}
	@JSGetter
	public Menu getParent() {return parent;}
	@JSFunction
	public void doQuery() {
		clear();
		query.query(this);
		compute();
	}		
	public void clear() { items.clear(); }
	@JSFunction
	public void addItem(ActionItem item) {
		items.add(item); 
	}
	public void nextPage() { page++; tc.sendMenu(this);}
	public void previousPage() {  page--; tc.sendMenu(this); }

	@JSFunction
	public void test() { System.err.println("TESTED"); }
	
	private void compute() {
		page = 0;
		computedItems.clear();
		
		if (items.isEmpty() && parent != null) {
			ActionItem item = new ActionItem("[Menu anterior]", parent, new ItemAction() {
				private static final long serialVersionUID = 1L;

				public void execute(Menu menu, ActionItem item) {
					menu.getParent().doQuery();
					menu.getTextCall().sendMenu(menu.getParent());
				}
			});					
			List<ActionItem> list = new ArrayList<ActionItem>();
			list.add(item);
			computedItems.put(0, list);
			return;
		}
		
		int p = 0;
		for (int i = 0; i < items.size(); i++) {
			List<ActionItem> list = computedItems.get(p);
			if (list == null) {
				list = new ArrayList<ActionItem>();
				computedItems.put(p, list);
			}

			ActionItem item = null;
			if (list.size() == 0 && parent != null) {
				item = new ActionItem("[Menu anterior]", parent, new ItemAction() {
					private static final long serialVersionUID = 1L;

					public void execute(Menu menu, ActionItem item) {
						menu.getTextCall().sendMenu(menu.getParent());
					}
				});					
				list.add(item);
			} else if (list.size() == 0 && p != 0) {
				item = new ActionItem("[Pág. anterior]", null, new ItemAction() {
					private static final long serialVersionUID = 1L;

					public void execute(Menu menu, ActionItem item) {
						menu.previousPage();
					}
				});
				list.add(item);
			} 
			item = items.get(i);
			list.add(item);

			if (list.size() == TextService.MAX_ITEMS - 1 && (i+1) != items.size() - 1) {
				item = new ActionItem("[Próx. página]", null, new ItemAction() {
					private static final long serialVersionUID = 1L;

					public void execute(Menu menu, ActionItem item) {
						menu.nextPage();
					}
				});
				list.add(item);
				p++;
			}
		}
	}

	public String[] getCurrentMenu() {
		List<ActionItem> items = computedItems.get(page);
		String[] itemTexts = new String[items.size()];
		int i = 0;
		for (ActionItem item : items) {
			itemTexts[i++] = item.getText();
		}
		return itemTexts;
	}

	public void itemSelected(int index) {
		List<ActionItem> items = computedItems.get(page);
		ActionItem item = items.get(index - 1);
		item.getAction().execute(this, item);
	}
	
	@Override
	public Object getDefaultValue(Class<?> typeHint) { return toString(); }
	
	@Override
	public String getClassName() { return "Menu"; }
}