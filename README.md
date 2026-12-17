# LogicFlow

LogicFlow is a Java Swing logic circuit simulator. Place parts, wire them, and watch signals flow.

## Controls

- Add parts from the top toolbar: Switch, LED, AND, OR, NOT, XOR, Clock.
- Drag a component to move it. It snaps to an open grid cell.
- Drag from an output pin to an input pin to add a wire.
- Click a switch to toggle it ON or OFF.
- Click a component or wire to select it. Press Delete or Backspace, or right-click, to delete it.
- Click Play (or press Space) to run the clock timer. Click Step to run one tick.
- Use Clear to remove every component and wire.
- Use Save and Load for `.json` circuit files.

## Presets

Choose a circuit from the Presets dropdown:

- Half Adder
- Clock XOR Demo

## Build and Run

Compile with Gson on the classpath:

```
javac -cp "lib/gson-2.11.0.jar" -d bin src/*.java
java -cp "bin:lib/gson-2.11.0.jar" Main
```

On Windows, use `;` instead of `:` in the run classpath.

Run the packaged JAR:

```
java -jar LogicFlow.jar
```
