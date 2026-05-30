package com.sh.multitone.shared;

import java.io.Serializable;
import java.util.Date;

@SuppressWarnings("serial")
public class RecordChange implements Serializable {
	public enum BasicTypes{STRING,INTEGER,BOOLEAN,DATE,DOUBLE,LONG};
	public int id;
	public String field;
	public String stringValue;
	public Integer intValue;
	public Double doubleValue;
	public Boolean boolValue;
	public Date dateValue;
	public long dateValueLong;
	public String dateValueString;
	public long longValue;
	public BasicTypes type;
	public String table;
	public String pk;
	public RecordChange() {		
	}
	public RecordChange(int id, String field, Object value) {
		this.id = id;
		init(field, value);
	}

	public RecordChange(int id, String field, Object value, String table, String pk) {
		this(id,field, value);
		this.table = table;
		this.pk = pk;
	}
	
	@SuppressWarnings("deprecation")
	private void init(String field, Object value) {
		this.field = field;
		if (value instanceof String) {
			stringValue = (String) value;
			type = BasicTypes.STRING;
		} else if (value instanceof Boolean) {
			boolValue = (Boolean) value;
			type = BasicTypes.BOOLEAN;
		} else if (value instanceof Date) {
			dateValue = (Date) value;	
			dateValueLong = dateValue.getTime();
			dateValueString = (dateValue.getYear() + 1900) + "-" + (dateValue.getMonth()+1) + "-" + dateValue.getDate();
			type = BasicTypes.DATE;
		} else if (value instanceof Double) {
			doubleValue = (Double) value;
			type = BasicTypes.DOUBLE;
		} else if (value instanceof Long) {
			longValue = (Long) value;
			type = BasicTypes.LONG;
		} else {
			intValue = (Integer) value;
			type = BasicTypes.INTEGER;
		}		
	}
	
}