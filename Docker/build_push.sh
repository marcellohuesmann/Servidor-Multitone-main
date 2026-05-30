#/bin/bash
docker build .. -t 905601911683.dkr.ecr.us-east-1.amazonaws.com/multitone-server -f ./Dockerfile
docker push 905601911683.dkr.ecr.us-east-1.amazonaws.com/multitone-server:latest