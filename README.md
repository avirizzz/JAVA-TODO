# To-Do List (Swing)

Simple modern-looking Java Swing To-Do list app.

Features:
- Add tasks (type and press Enter or click Add)
- Delete selected tasks (select and press Delete or click Delete Selected)
- Edit by double-clicking a task
- Priorities: Low, Medium, High
- Filter by priority and search
- Copy task text to clipboard
- Save/load tasks to `tasks.txt` in the app folder
- Keyboard shortcuts: Enter to add, Delete to remove, Ctrl+S to save

Requirements:
- Java 11+ (should work on Java 8 but ISO date parsing uses Java 8 time API)

How to compile and run (PowerShell):

```powershell
# compile
javac "TodoListApp.java"

# run
java TodoListApp
```

Notes:
- The app writes `tasks.txt` to the current working directory (where you run the app).
- For a more modern look, you can add FlatLaf or use a different look-and-feel.

Enjoy!
