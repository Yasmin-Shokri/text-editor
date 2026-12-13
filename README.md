# Text Editor

A feature-rich Java text editor developed as part of university coursework in Data Structures and Algorithms. The project combines custom data structures with a graphical editing environment, editing history, version management, live word statistics, and integrated development-oriented tools.

## Overview

The application is a multiline text editor built using Java and Swing, with a focus on implementing and applying fundamental data structures in a practical software project.

Beyond core text editing, it provides document history and version navigation, real-time word statistics, syntax highlighting for multiple programming languages, and a customizable graphical interface. Additional tools, including a file explorer and integrated terminal, extend the editor into a lightweight development environment.

The project emphasizes data structure implementation, algorithmic efficiency, object-oriented design, and the integration of independently developed components into a cohesive application.

## Features

### Text Editing

- Multiline text editing
- Character and text insertion and deletion
- Line manipulation
- Cursor navigation
- Multiple document tabs
- Document creation, opening, and saving
- Sample text loading
- Find functionality with next and previous match navigation
- Line and word selection
- Line commenting
- Line movement
- Undo and redo
- Bookmarks and navigation

### Editing History and Version Management

- Tracking editing operations
- Editing session management
- Document history
- Version management
- History and version visualization
- Tree-based history representation
- Navigation between recorded versions

### Live Word Statistics

- Live word counting
- Word frequency tracking
- Alphabetical ordering for words with equal frequency
- Word statistics panel
- Cursor-based word inspection
- Statistics validation and checking

### Syntax Highlighting

Syntax highlighting for:

- Java
- Python
- C and C++
- JavaScript and TypeScript
- JSON
- HTML and XML
- Plain text

Language detection is supported through file extensions.

### Graphical Interface

- Dark and light themes
- Adjustable editor zoom
- Configurable font size and font family
- Multiple editor panels
- Status information
- File explorer panel
- Integrated terminal
- History and tree visualization panels
- Bookmarks panel
- Word statistics panel
- Keyboard shortcuts
- Configurable workspace layout

### File Explorer

- Directory navigation
- File opening
- Folder selection
- File creation
- Folder creation
- File renaming
- Explorer refresh

### Integrated Terminal

- Embedded system shell
- Terminal output and command interaction
- Clear and restart controls
- Platform-dependent shell integration

## Data Structures

The project implements and utilizes custom data structures, including:

- Dynamic arrays
- Linked positional lists
- Positional list abstractions
- Trees and linked trees
- Stacks
- Queues
- Iterators and iterable collections
- Structures for managing editing operations and document versions
- Custom structures for efficient word statistics

These implementations are used throughout the editor to support text manipulation, history management, version organization, traversal, and text analysis.

## Concepts

- Object-Oriented Programming
- Abstract Data Types (ADTs)
- Data Structures and Algorithms
- Encapsulation and modular design
- Iterators and Iterable collections
- Algorithmic complexity
- Text processing
- Editing operation tracking
- Version management
- Tree traversal and visualization
- Real-time statistics
- GUI development and event-driven programming

## Technologies

- Java
- Java Swing
- AWT
- Custom data structures
- Object-oriented design

## Requirements

- JDK 11 or later
- A Java-compatible development environment or command-line tools

## Getting Started

### Clone the Repository

```bash
git clone <repository-url>
cd <repository-directory>
```

### Compile

Compile the Java source files using your preferred Java development environment or command-line workflow.

### Run

Launch the application's main entry point:

```text
gui.Main
```

The exact compilation and execution commands depend on the source directory configuration and classpath setup.

## Project Structure

| Package | Description |
|---|---|
| `editor` | Core text editing functionality |
| `gui` | Graphical interface, editor panels, themes, terminal, explorer, and visualizations |
| `ds` | Custom data structures and implementations |
| `history` | Editing operations, sessions, history, and version management |
| `stats` | Word statistics and frequency analysis |
| `check` | Self-checks and validation |

## Purpose

This project explores the practical application of fundamental data structures and algorithms through the development of a progressively extended text editor.

By combining document editing, history and version management, live text statistics, syntax highlighting, and development-oriented GUI tools, it demonstrates how custom data structures and object-oriented design can be used to build a modular and extensible software application.

The project serves both as a functional editor and as an implementation-oriented study of data structures, algorithmic efficiency, and software engineering.
