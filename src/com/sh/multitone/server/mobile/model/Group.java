package com.sh.multitone.server.mobile.model;

import com.sh.multitone.shared.StaffGroup;
import com.sh.multitone.shared.StaffGroup.StaffGroupTypes;

@SuppressWarnings("unused")
public class Group {
	private int id;
	private StaffGroupTypes type;
	private String name;
	public Group(StaffGroup sg) {
		id = sg.getIdStaffGroup();
		type = StaffGroupTypes.values()[sg.getIdStaffGroupType()];
		name = sg.getStaffGroup();
	}
}
