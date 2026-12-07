# Builds and tests with nothing but a JDK (21 or newer).
JAVAC   ?= javac
JAVA    ?= java
JAR     ?= jar
RELEASE ?= 21
BUILD   := build
FLAGS   := --release $(RELEASE) -encoding UTF-8

.PHONY: build test start terminal clean

build:
	@rm -rf $(BUILD)/classes && mkdir -p $(BUILD)/classes
	@find src -name '*.java' > $(BUILD)/sources.txt
	$(JAVAC) $(FLAGS) -Xlint:all -Werror -d $(BUILD)/classes @$(BUILD)/sources.txt
	$(JAR) --create --file $(BUILD)/toolsuite.jar --main-class toolsuite.Main -C $(BUILD)/classes .

test: build
	@rm -rf $(BUILD)/test-classes && mkdir -p $(BUILD)/test-classes
	@find test -name '*.java' > $(BUILD)/test-sources.txt
	$(JAVAC) $(FLAGS) -cp $(BUILD)/classes -d $(BUILD)/test-classes @$(BUILD)/test-sources.txt
	$(JAVA) -Xmx64m -Djava.awt.headless=true -cp $(BUILD)/classes:$(BUILD)/test-classes toolsuite.testing.TestRunner $(BUILD)/test-classes

start: build
	$(JAVA) -jar $(BUILD)/toolsuite.jar

terminal: build
	$(JAVA) -jar $(BUILD)/toolsuite.jar --terminal

clean:
	rm -rf $(BUILD)
