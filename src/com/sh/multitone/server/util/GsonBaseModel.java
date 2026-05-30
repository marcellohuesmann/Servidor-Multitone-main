package com.sh.multitone.server.util;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map.Entry;

import com.extjs.gxt.ui.client.data.BaseModel;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonPrimitive;
import com.google.gson.JsonSerializationContext;
import com.google.gson.JsonSerializer;

public class GsonBaseModel {
	public static final Gson gson = new GsonBuilder().registerTypeAdapter(BaseModel.class, new BaseModelTypeAdapter()).create();
	
	private static class BaseModelTypeAdapter implements JsonSerializer<BaseModel>, JsonDeserializer<BaseModel>{
		@Override
		public JsonElement serialize(BaseModel model, Type type, JsonSerializationContext context) {
			JsonObject json = new JsonObject();
			for (String key : model.getPropertyNames()) {
				Object data = model.get(key);
				JsonElement e;
				if (data instanceof BaseModel) {
					e = gson.toJsonTree(((BaseModel) data).getProperties());
				} else {
					e = gson.toJsonTree(data);
				}
				json.add(key, e);				
			}
			return json;
		}

		@Override
		public BaseModel deserialize(JsonElement el, Type type, JsonDeserializationContext context) throws JsonParseException {			
			BaseModel model = new BaseModel();
			deserialize(model, el.getAsJsonObject());
			return model;
		}
		
		private void deserialize(BaseModel model, JsonElement json) {
			JsonObject o = json.getAsJsonObject();
			Iterator<Entry<String, JsonElement>> it = o.entrySet().iterator();
			while (it.hasNext()) {
				Entry<String, JsonElement> e = it.next();
				String prop = e.getKey();
				JsonElement el = e.getValue();
				if (el.isJsonArray()) {
					List<BaseModel> modelList = new ArrayList<BaseModel>();
					JsonArray ar = el.getAsJsonArray();
					for (int i = 0; i < ar.size(); i++) {
						BaseModel item = new BaseModel();
						deserialize(item, ar.get(i));
						modelList.add(item);
					}
					model.set(prop, modelList);
				} else {
					if (el.isJsonPrimitive()) {
						JsonPrimitive p = el.getAsJsonPrimitive();
						if (p.isNumber()) {
							model.set(prop, p.getAsNumber().intValue());
						} else {
							model.set(prop, gson.fromJson(el, Object.class));
						}
					}
				}
			}
		}
	}
}
