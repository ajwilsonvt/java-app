# Builds and tests with nothing but a JDK (8 or newer).
JAVAC   ?= javac
JAVA    ?= java
JAR     ?= jar
RELEASE ?= 8
BUILD   := build

ifeq ($(shell $(JAVAC) -version 2>&1 | grep -q '1\.8' && echo legacy),legacy)
  TARGET_FLAGS := -source 1.8 -target 1.8
else
  TARGET_FLAGS := --release $(RELEASE) -Xlint:-options
endif

.PHONY: build test start clean

build:
	@mkdir -p $(BUILD)/classes
	@find src -name '*.java' > $(BUILD)/sources.txt
	$(JAVAC) $(TARGET_FLAGS) -encoding UTF-8 -Xlint:all -d $(BUILD)/classes @$(BUILD)/sources.txt
	$(JAR) cfe $(BUILD)/toolsuite.jar toolsuite.Main -C $(BUILD)/classes .

test: build
	@mkdir -p $(BUILD)/test-classes
	@find test -name '*.java' > $(BUILD)/test-sources.txt
	$(JAVAC) $(TARGET_FLAGS) -encoding UTF-8 -cp $(BUILD)/classes -d $(BUILD)/test-classes @$(BUILD)/test-sources.txt
	$(JAVA) -Xmx64m -cp $(BUILD)/classes:$(BUILD)/test-classes toolsuite.testing.TestRunner $(BUILD)/test-classes

start: build
	$(JAVA) -jar $(BUILD)/toolsuite.jar

clean:
	rm -rf $(BUILD)
