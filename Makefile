.PHONY: build clean

build:
	mvn -f expense-report-app/pom.xml clean package

clean:
	mvn -f expense-report-app/pom.xml clean
