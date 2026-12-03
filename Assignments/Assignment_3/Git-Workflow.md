# Git Fundamentals and Collaboration

## 1. Repository Creation

The Student Record Application was added to the existing HCL Git repository under Assignments/Assignment_3.

The application uses Core Java and stores student ID, name, and course information.

## 2. Feature Branch and Merge

Created a feature branch:

git switch -c feature/student-search

Implemented student search by ID using Java Streams.

Committed the feature:

git commit -m "feat(assignment-3): add student search"

Merged the feature into main:

git switch main
git merge --no-ff feature/student-search -m "Merge student search feature"

Merge commit: 13d62eb

## 3. Merge Conflict and Resolution

Created two branches from main:

conflict/branch-a
conflict/branch-b

Both branches modified the same project status line in README.md.

Branch A changed it to:
Feature A completed.

Branch B changed it to:
Feature B completed.

When branch B was merged into main, Git reported a content conflict.

The conflict was resolved manually by replacing the conflicting content with:

All features completed.

The resolved file was staged and committed:

git add Assignments/Assignment_3/README.md
git commit -m "merge: resolve README conflict"

Conflict resolution commit: 04f7220

## 4. .gitignore

A .gitignore file was created to exclude:
- Java compiled class files
- Maven build output and temporary files
- Gradle build files
- IntelliJ IDEA configuration
- Eclipse configuration
- Log files
- Operating system files

## 5. Remote Repository Operations

The existing GitHub remote was reused:

git remote -v

The repository is connected to the existing GitHub repository.

Push operation:

git push

Pull operation:

git pull --ff-only origin main

The push publishes local commits to GitHub. The pull retrieves remote changes using fast-forward only.

## 6. Commit History

Initial application:
2171135

Student search feature:
c01c050

Feature merge:
13d62eb

Branch A:
f533896

Branch B:
db15184

Branch A merge:
5924fc1

Conflict resolution:
04f7220

## 7. Conclusion

This assignment demonstrates Git repository usage, feature branching, commits, branch merging, deliberate merge conflict creation, conflict resolution, .gitignore configuration, and remote repository operations.