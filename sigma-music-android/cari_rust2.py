import os
import subprocess

# Cari Cargo.toml
result = subprocess.run(['find', os.path.expanduser('~'), '-maxdepth', '3', '-name', 'Cargo.toml'], capture_output=True, text=True)
print("=== CARGO.TOML ===")
print(result.stdout)

# Cari file .rs juga
result2 = subprocess.run(['find', os.path.expanduser('~'), '-maxdepth', '3', '-name', '*.rs'], capture_output=True, text=True)
print("=== FILE .RS ===")
print(result2.stdout)
