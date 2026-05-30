#!/bin/bash
docker run --name multitone_test \
-e "MYSQL_ADDR=192.168.1.110" \
-e "MYSQL_PORT=3306" \
-e "MYSQL_USER=multitone_user" \
-e "MYSQL_PWD=multitone" \
-e "MYSQL_DB=multitone_h9j" \
-e "MULTITONE_CONFIG_PATH=/opt/multitone/" \
-v multitone:/opt/multitone \
-it 905601911683.dkr.ecr.us-east-1.amazonaws.com/multitone-server