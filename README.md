# Core-API
A Springboot container providing an API interface to the mysql cfans_oaespino_urbanwood database.  The interface is a web service running on port 8080. The Core-API project includes the crawler functions.

*	Installed to: /swadm/urbanwoodkms/core-api
*	Git repository: https://github.umn.edu/urbanwoodkms/core-api
*	Builds with java > 11.07 build 2020-4-14

To update and build:

1. cd /swadm/urbanwoodkms/core-api
1. git pull
1. mvn compile just to compile classes or mvn package to create jar and run tests

To start springboot api:
1. cd /swadm/urbanwoodkms/core-api
1. nohup java –jar demo-0.0.1-SNAPSHOT.jar &

Note: jar file is written to core-api/Target.   Build test results are written to core-api/target/surefire-reports
