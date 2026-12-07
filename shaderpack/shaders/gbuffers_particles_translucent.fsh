#version 120

// Translucent particles: smoke, potion swirls and Beyonder's power effects. Drawn premultiplied, so a
// glowing piece can add its light (alpha 0) while smoke still covers what is behind it.
#define FLAT_LIGHT
#define PARTICLE
#define PARTICLE_TRANSLUCENT
#include "/lib/lit.fsh.glsl"
