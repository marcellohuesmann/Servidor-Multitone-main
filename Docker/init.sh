#!/bin/sh

if [ -n "${MULTITONE_CONFIG_PATH}" ];
then
	echo "Configuring MULTITONE_CONFIG_PATH"
	chown tomcat7:tomcat7 ${MULTITONE_CONFIG_PATH}
	
	if [ ! -f "${MULTITONE_CONFIG_PATH}multitone.properties" ];
	then
		echo "interfaces=MV" > "${MULTITONE_CONFIG_PATH}multitone.properties"
		chown tomcat7:tomcat7 "${MULTITONE_CONFIG_PATH}multitone.properties" 
	fi
fi

