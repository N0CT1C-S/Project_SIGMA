import os

home = os.path.expanduser("~")
rust_projects = []

for root, dirs, files in os.walk(home):
    # Skip hidden dan folder besar
    dirs[:] = [d for d in dirs if not d.startswith('.') and d not in ('node_modules', 'target', '__pycache__', 'venv')]
    if 'Cargo.toml' in files:
        rust_projects.append(root)

print("Project Rust ditemukan:")
for p in rust_projects:
    print(p)
