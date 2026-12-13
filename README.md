# Text Editor

A Java-based text editing application developed as part of university coursework in Data Structures and Algorithms. The project focuses on implementing text editing functionality using custom data structures while exploring efficient data organization, manipulation, and version management.

## Overview

The application is a multiline text editor built around custom data structures and object-oriented design. It provides core text editing functionality alongside an editing history system that records editing operations and manages document versions.

The project demonstrates how fundamental data structures and algorithms can be applied to a practical application, with an emphasis on modularity, data organization, and efficient manipulation.

## Features

- Multiline text editing
- Character and text insertion and deletion
- Line splitting and merging
- Cursor navigation and text manipulation
- Document loading and saving
- Search functionality
- Bookmarks and navigation
- Editing history and operation tracking
- Version management
- History visualization and navigation
- Custom data structures for text and history management

## Editing History

The history system extends the editor by tracking editing operations and organizing document changes into manageable history records and versions.

It introduces dedicated components for representing edits, managing editing sessions, maintaining history, and handling versions.

This functionality provides a foundation for exploring how editing operations can be recorded, organized, and represented using data structures.

## Data Structures

The project implements and uses custom data structures, including:

- Dynamic arrays
- Linked positional lists
- Trees and linked trees
- Positional list abstractions
- Iterators and iterable collections
- Structures for managing editing operations and document history

These implementations support document manipulation and history organization while providing practical experience with abstract data types and data structure design.

## Concepts

- Object-Oriented Programming
- Abstract Data Types (ADTs)
- Data Structures and Algorithms
- Iterators and Iterable collections
- Encapsulation and modular design
- Algorithmic complexity
- Text manipulation
- Operation tracking and version management
- Data organization and traversal

## Technologies

- Java
- Java Swing
- Custom data structures
- Object-oriented design

## Getting Started

### Requirements

- JDK 11 or later
- A Java-compatible development environment or command-line tools

### Running the Project

1. Clone the repository.
2. Ensure the required JDK is installed.
3. Open the project in your preferred Java development environment.
4. Configure the source directory and required packages.
5. Compile the Java source files.
6. Run the application's main entry point.

The exact compilation and execution commands depend on the project's source layout and IDE configuration.

## Project Structure

The project is organized into packages responsible for different aspects of the application:

- `editor` — Core text editing functionality
- `gui` — User interface and visualization components
- `ds` — Custom data structures and their implementations
- `history` — Editing operations, sessions, history, and version management
- `check` — Self-checks and validation

## Purpose

This project combines practical text editing functionality with the implementation and application of fundamental data structures and algorithms.

By extending the editor with an editing history system, it explores how data structures can be used to represent, organize, and manage changes to a document while maintaining a modular and extensible software design.
