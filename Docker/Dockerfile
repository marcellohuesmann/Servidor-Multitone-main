FROM maluuba/tomcat7-java8

ADD ./Docker/start-tomcat.sh /opt/start-tomcat.sh
# ADD ./Docker/catalina.properties /etc/tomcat7/catalina.properties
ADD ./Docker/shared/axis1.4/lib/ /var/lib/tomcat7/lib/
ADD ./Docker/shared/jaxws-ri/lib/ /var/lib/tomcat7/lib/
ADD ./WebContent/WEB-INF/lib/mysql-connector-java-5.1.49-bin.jar /var/lib/tomcat7/lib/mysql-connector-java-5.1.49-bin.jar
ADD ./Docker/init.sh /deployment/init.sh
ADD ./Docker/MultitoneServer12.6.war /deployment/ROOT.war

RUN chown tomcat7:tomcat7 /var/lib/tomcat7/lib/mysql-connector-java-5.1.49-bin.jar
# RUN chown root:tomcat7 /etc/tomcat7/catalina.properties
RUN chown -R root:tomcat7 /var/lib/tomcat7/lib/