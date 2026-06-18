import os
import re

def find_kotlin_files(root):
    kt_files = []
    for dirpath, _, filenames in os.walk(root):
        for f in filenames:
            if f.endswith('.kt'):
                kt_files.append(os.path.join(dirpath, f))
    return kt_files

def parse_imports(lines):
    imports = []
    import_re = re.compile(r'^\s*import\s+([\w\.]+)')
    for i,l in enumerate(lines):
        m = import_re.match(l)
        if m:
            imports.append((i, m.group(1)))
    return imports

def is_import_used(import_path, lines_after_imports):
    # check if any part of the path appears as a word in code
    parts = import_path.split('.')
    for line in lines_after_imports:
        for p in parts:
            if re.search(r'\b'+re.escape(p)+r'\b', line):
                return True
    return False

def process_file(path):
    with open(path, 'r', encoding='utf-8') as f:
        lines = f.readlines()
    imports = parse_imports(lines)
    if not imports:
        return False
    keep_indices = set()
    for idx, imp in imports:
        after = lines[idx+1:]
        if is_import_used(imp, after):
            keep_indices.add(idx)
    if len(keep_indices)==len(imports):
        return False
    # write new file
    with open(path,'w',encoding='utf-8') as f:
        for i,l in enumerate(lines):
            if i not in imports or i in keep_indices:
                f.write(l)
    return True

def main():
    root = os.path.join(os.getcwd(),'AndroidStudioProjects','versahud','app','src','main','java')
    kt_files=find_kotlin_files(root)
    total=0
    for f in kt_files:
        if process_file(f):
            total+=1
    print(f'Processed {total} files with unused imports removed.')

if __name__=='__main__':
    main()
