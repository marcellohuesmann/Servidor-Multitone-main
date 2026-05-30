#!/bin/sh


if [ -f /deployment/init.sh ];
then
        echo "Running custom init script"
        chmod +x /deployment/init.sh
        /deployment/init.sh
fi

if [ -d /deployment ];
then
        echo "Mapping deployed wars"
        rm -rf /var/lib/tomcat7/webapps
        ln -s /deployment /var/lib/tomcat7/webapps
fi

if [ -n "${Xmx}" ];
then
        sed -i s/Xmx.*\ /Xmx${Xmx}\ /g /etc/default/tomcat7
fi

if [ -n "${MULTITONE_CONFIG_PATH}" ];
then
	echo "Configuring MULTITONE_CONFIG_PATH=${MULTITONE_CONFIG_PATH}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmultitone_config_path=${MULTITONE_CONFIG_PATH}"
fi

if [ -n "${MYSQL_ADDR}" ];
then
	echo "Configuring MYSQL_ADDR=${MYSQL_ADDR}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmysql_addr=${MYSQL_ADDR}"
fi

if [ -n "${MYSQL_PORT}" ];
then
	echo "Configuring MYSQL_PORT=${MYSQL_PORT}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmysql_port=${MYSQL_PORT}"
fi

if [ -n "${MYSQL_USER}" ];
then
	echo "Configuring MYSQL_USER=${MYSQL_USER}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmysql_user=${MYSQL_USER}"
fi

if [ -n "${MYSQL_PWD}" ];
then
	echo "Configuring MYSQL_PWD=${MYSQL_PWD}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmysql_pwd=${MYSQL_PWD}"
fi

if [ -n "${MYSQL_DB}" ];
then
	echo "Configuring MYSQL_DB=${MYSQL_DB}"
	MULTITONE_OPTS="${MULTITONE_OPTS} -Dmysql_db=${MYSQL_DB}"
fi

if [ -n "${MULTITONE_OPTS}" ];
then
	echo "Configuring Java MySQL ENV:"
	JAVA_OPTS="${JAVA_OPTS} ${MULTITONE_OPTS}"
	echo ${JAVA_OPTS}
fi	

if [ -n "${JAVA_OPTS}" ];
then
        # Add any Java opts that are set in the container
        echo "Adding JAVA OPTS"
        echo "JAVA_OPTS=\"\${JAVA_OPTS} ${JAVA_OPTS} \"" >> /etc/default/tomcat7
fi

if [ -n "${JAVA_HOME}" ];
then
	# Add java home if set in container
	echo "Adding JAVA_HOME"
	echo "JAVA_HOME=\"${JAVA_HOME}\"" >> /etc/default/tomcat7
fi

chown -R tomcat7:tomcat7 /deployment
service tomcat7 restart

sleep infinity

#Override the exit command to prevent accidental container distruction 
echo 'alias exit="echo Are you sure? this will kill the container. use Ctrl + p, Ctrl + q to detach or ctrl + d to exit"' > ~/.bashrc

#Run bash to keep container running and provide interactive mode
bash