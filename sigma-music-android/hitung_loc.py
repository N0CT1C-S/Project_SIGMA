import os
import glob

def hitung_loc():
    home = os.path.expanduser("~")
    
    # Folder project yang mau di-scan
    folders = [
        os.path.join(home, "jester-projects"),
        os.path.join(home, "monoplay"),
        os.path.join(home, "wa-bot-qwen"),
    ]
    
    total_files = 0
    total_lines = 0
    semua_file = []
    
    for folder in folders:
        if not os.path.exists(folder):
            continue
        for root, dirs, files in os.walk(folder):
            # Skip venv dan __pycache__
            dirs[:] = [d for d in dirs if d not in ('venv', '__pycache__', '.git', '.idea', 'node_modules')]
            for file in files:
                if file.endswith('.py'):
                    filepath = os.path.join(root, file)
                    try:
                        with open(filepath, 'r', encoding='utf-8', errors='ignore') as f:
                            lines = len(f.readlines())
                        rel_path = os.path.relpath(filepath, home)
                        semua_file.append((rel_path, lines))
                        total_lines += lines
                        total_files += 1
                    except Exception as e:
                        print(f"Gagal baca {filepath}: {e}")
    
    # Sort by folder, then by filename
    semua_file.sort(key=lambda x: x[0])
    
    print("=" * 60)
    print("  STATISTIK KODE PYTHON DI LAPTOP SIGMA")
    print("=" * 60)
    print(f"\nTotal file Python : {total_files}")
    print(f"Total baris kode  : {total_lines:,}")
    print(f"\n{'File':<50} {'LOC':>8}")
    print("-" * 60)
    
    current_folder = ""
    for rel_path, lines in semua_file:
        folder = os.path.dirname(rel_path)
        if folder != current_folder:
            current_folder = folder
            print(f"\n[{current_folder}/]")
        filename = os.path.basename(rel_path)
        print(f"  {filename:<46} {lines:>8}")
    
    print("-" * 60)
    print(f"{'TOTAL':<50} {total_lines:>8,}")
    print("=" * 60)

if __name__ == "__main__":
    hitung_loc()
