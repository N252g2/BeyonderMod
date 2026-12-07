#version 120

// Particles: sparks, smoke, potion swirls and Beyonder's power effects. Drawn premultiplied (see shaders.properties), so a glowing piece adds its light
// while smoke and cards still cover what is behind them.
#define FLAT_LIGHT
#define PARTICLE
#define PREMULTIPLIED
#include "/lib/lit.fsh.glsl"
