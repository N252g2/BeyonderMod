#version 120

// Translucent particles, when Iris draws them apart from the rest. Drawn premultiplied (see shaders.properties), so a glowing piece adds its light
// while smoke and cards still cover what is behind them.
#define FLAT_LIGHT
#define PARTICLE
#define PREMULTIPLIED
#include "/lib/lit.fsh.glsl"
