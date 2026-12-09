"""Compile-checks the shader pack with glslangValidator the way Iris sees it, and the mod's own
post-processing shaders (the Tingen grade, Spirit Vision, potion visions, losing control).

Usage: python3 tools/check_shaders.py [path/to/glslangValidator]
"""
import os
import re
import subprocess
import sys
import tempfile

ROOT = os.path.join(os.path.dirname(__file__), "..", "shaderpack", "shaders")
VALIDATOR = sys.argv[1] if len(sys.argv) > 1 else "glslangValidator"
IRIS_MACROS = """
#define MC_RENDER_STAGE_NONE 0
#define MC_RENDER_STAGE_SKY 1
#define MC_RENDER_STAGE_SUNSET 2
#define MC_RENDER_STAGE_CUSTOM_SKY 3
#define MC_RENDER_STAGE_SUN 4
#define MC_RENDER_STAGE_MOON 5
#define MC_RENDER_STAGE_STARS 6
#define MC_RENDER_STAGE_VOID 7
"""


def expand(path, seen=()):
    out = []
    for line in open(path):
        m = re.match(r'\s*#include\s+"(/[^"]+)"', line)
        if m:
            inc = os.path.join(ROOT, m.group(1).lstrip("/"))
            out.append(expand(inc, seen + (path,)))
        else:
            out.append(line)
    return "".join(out)


# Iris defines DISTANT_HORIZONS when Distant Horizons is installed, and Voxy defines VOXY: check
# every program all three ways.
VARIANTS = (("", ""), (" (with Distant Horizons)", "#define DISTANT_HORIZONS\n"), (" (with Voxy)", "#define VOXY 3\n"))

# Without dh_terrain Iris turns Distant Horizons off ("Incompatible pack for DH").
for required in ("dh_terrain.vsh", "dh_terrain.fsh"):
    assert os.path.exists(os.path.join(ROOT, required)), f"{required} is missing: Distant Horizons would be switched off"

failed = 0
for name in sorted(os.listdir(ROOT)):
    if not name.endswith((".vsh", ".fsh")):
        continue
    for label, extra in VARIANTS:
        src = expand(os.path.join(ROOT, name))
        lines = src.split("\n")
        assert lines[0].startswith("#version")
        src = lines[0] + "\n" + IRIS_MACROS + extra + "\n".join(lines[1:])
        stage = "vert" if name.endswith(".vsh") else "frag"
        with tempfile.NamedTemporaryFile("w", suffix="." + stage, delete=False) as f:
            f.write(src)
        r = subprocess.run([VALIDATOR, f.name], capture_output=True, text=True)
        os.unlink(f.name)
        if r.returncode != 0:
            failed += 1
            print(f"FAIL {name}{label}\n{r.stdout}{r.stderr}")
# Voxy's patches: Voxy pastes them into its own GLSL 460 LOD shader, after declaring its parameter
# struct and the uniforms voxy.json names, and calls voxy_emitFragment. Rebuild that around each.
import json
VOXY_TYPES = {"sunAngle": "float", "frameTimeCounter": "float", "rainStrength": "float", "nightVision": "float",
              "moonPhase": "int", "shadowLightPosition": "vec3", "gbufferModelView": "mat4", "fogColor": "vec3",
              "fogEnd": "float", "viewWidth": "float", "viewHeight": "float", "vxProjInv": "mat4", "vxRenderDistance": "int"}
cfg = json.load(open(os.path.join(ROOT, "voxy.json")))
assert "//" not in open(os.path.join(ROOT, "voxy.json")).read(), "voxy.json: Voxy escapes quotes after // and breaks the JSON"
for patch in ("voxy_opaque.glsl", "voxy_translucent.glsl"):
    head = "#version 460 core\n" + "".join(f"uniform {VOXY_TYPES[u]} {u};\n" for u in cfg["uniforms"]) + """
struct VoxyFragmentParameters { vec4 sampledColour; vec2 tile; vec2 uv; uint face; uint modelId; vec2 lightMap;
    vec4 tinting; uint customId; };
void voxy_emitFragment(VoxyFragmentParameters parameters);
void main() { voxy_emitFragment(VoxyFragmentParameters(vec4(1), vec2(0), vec2(0), 2u, 0u, vec2(0.5), vec4(1), 0u)); }
"""
    with tempfile.NamedTemporaryFile("w", suffix=".frag", delete=False) as f:
        f.write(head + open(os.path.join(ROOT, patch)).read())
    r = subprocess.run([VALIDATOR, f.name], capture_output=True, text=True)
    os.unlink(f.name)
    if r.returncode != 0:
        failed += 1
        print(f"FAIL {patch}\n{r.stdout}{r.stderr}")
# The mod's post-processing programs (vanilla's post-chain format: plain GLSL 150, no includes).
POST = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "beyonder", "shaders", "program")
for name in sorted(os.listdir(POST)):
    if not name.endswith((".vsh", ".fsh")):
        continue
    stage = "vert" if name.endswith(".vsh") else "frag"
    with tempfile.NamedTemporaryFile("w", suffix="." + stage, delete=False) as f:
        f.write(open(os.path.join(POST, name)).read())
    r = subprocess.run([VALIDATOR, f.name], capture_output=True, text=True)
    os.unlink(f.name)
    if r.returncode != 0:
        failed += 1
        print(f"FAIL post/{name}\n{r.stdout}{r.stderr}")
print("all shaders compile" if not failed else f"{failed} shader(s) failed")
sys.exit(1 if failed else 0)
