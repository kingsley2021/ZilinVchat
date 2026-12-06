"""Compare base APK payloads byte-for-byte via SHA-256, offline; no data extraction to disk."""
import argparse, hashlib, re, zipfile
def payloads(path):
    with zipfile.ZipFile(path) as z:
        out={}
        for info in z.infolist():
            if not re.fullmatch(r'classes(?:[0-9]+)?\.dex|resources\.arsc|AndroidManifest\.xml|res/.*|lib/.*',info.filename) or info.is_dir():
                continue
            if info.filename in out: raise ValueError("Duplicate entry: "+info.filename)
            h=hashlib.sha256()
            with z.open(info) as f:
                for block in iter(lambda:f.read(1024*1024),b''): h.update(block)
            out[info.filename]=(info.file_size,h.hexdigest())
        return out
if __name__=="__main__":
    p=argparse.ArgumentParser(description=__doc__)
    p.add_argument("old_base");p.add_argument("new_base");args=p.parse_args()
    a,b=payloads(args.old_base),payloads(args.new_base)
    diffs=[k for k in sorted(a.keys()|b.keys()) if a.get(k)!=b.get(k)]
    for k in diffs: print("DIFF",k,a.get(k),b.get(k))
    print("Compared",len(a.keys()|b.keys()),"entries; differences",len(diffs))
    print("DEX identical:",not any(re.fullmatch(r'classes(?:[0-9]+)?\.dex',k) for k in diffs))
    print("Resource payloads identical:",not any(k=="resources.arsc" or k.startswith("res/") for k in diffs))
    print("Only compares included base entries; does not verify signatures, splits, channel or runtime behavior.")
