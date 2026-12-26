#version 300 es
precision highp float;
precision highp int;
in vec2 vUv;
out vec4 result;

uniform sampler2D uSource;
uniform sampler2D uLast;
uniform vec2 uSize;
uniform vec4 uTime;    // new and persistent seeds, seconds, previous frame valid
uniform vec4 uLens;    // softness, radial distortion, falloff, diffusion
uniform vec4 uDetail;  // lateral color, edge gain, halation, gate movement
uniform vec4 uGrain;   // luma, chroma, virtual samples on long edge, film
uniform vec4 uCurve;   // shoulder, white clip, contrast, black
uniform vec4 uColor;   // saturation, warmth, exposure response, white balance lag
uniform vec4 uGrade;   // contrast, saturation, warmth, tint
uniform vec4 uLight;   // lift, shadow, light, gate flicker

float luma(vec3 c) { return dot(c, vec3(.2126, .7152, .0722)); }
vec3 tint(float warmth, float green) { return vec3(.135*warmth, -.1*green, -.145*warmth); }

// A repeatable integer avalanche on the virtual raster. One persistent and one
// time-varying field let electronic noise retain a small fixed-pattern component.
vec3 random3(vec2 pos, float seed) {
    uvec3 x = uvec3(floor(pos+4096.0), seed*16777215.0);
    x = x*1664525u + 1013904223u;
    x += x.yzx*x.zxy;
    x ^= x >> 16u;
    x += x.yzx*x.zxy;
    return vec3(x >> 8u) * (1.0/16777216.0) - .5;
}

void main() {
    vec2 unit = uSize/max(uSize.x, uSize.y);
    vec2 d = vUv*2.0-1.0;
    float radius = dot(d, d)*.5;
    vec2 uv = .5 + .5*d*(1.0 - uLens.y*.135*(1.0-radius));
    vec3 frame = random3(vec2(23.0, 7.0), uTime.x);
    float phase = uTime.z*3.3 + uTime.y*90.0;
    uv += uDetail.w*(vec2(sin(phase), cos(phase*.64))*.0009 + .0024*frame.rg)/unit;
    float raster = max(120.0, uGrain.z);
    vec2 dx = vec2((.9+uLens.x)/raster/unit.x, 0.0);
    vec2 dy = vec2(0.0, (.9+uLens.x)/raster/unit.y);
    vec3 sharp = texture(uSource, uv).rgb;
    vec3 surround = (texture(uSource, uv+dx).rgb + texture(uSource, uv-dx).rgb +
                     texture(uSource, uv+dy).rgb + texture(uSource, uv-dy).rgb)*.25;
    vec3 c = mix(sharp, surround, .82*uLens.x);
    vec2 shift = d*radius*uDetail.x*1.8/(unit*raster);
    c.rb += vec2(texture(uSource, uv+shift).r, texture(uSource, uv-shift).b)-sharp.rb;

    // Broad light scatter and lens shading operate in approximately linear light.
    vec3 wide = textureLod(uSource, uv, max(1.0, log2(max(uSize.x, uSize.y)/72.0))).rgb;
    vec3 energy = max(c, vec3(0.0));
    energy *= energy;
    energy = mix(energy, wide*wide, .25*uLens.w);
    float halo = max(0.0, luma(wide)-luma(c))*smoothstep(.28,.82,luma(wide));
    energy += vec3(.28,.055,.012) * uDetail.z * halo;
    energy *= 1.0-uLens.z*radius*(.72+.22*radius);
    energy *= 1.0+uLight.w*(frame.g*.13+.03*sin(phase*1.7));
    c = sqrt(max(vec3(0.0), energy));
    c += vec3(luma(sharp-surround)*uDetail.y*.58);

    // A one-frame lag relative to the image-wide mean models a slow response
    // on bright transitions, without reading a meter back across the GPU boundary.
    vec3 mean = textureLod(uSource, vec2(.5), 15.0).rgb;
    vec3 change = (mean - textureLod(uLast, vec2(.5), 15.0).rgb) * uTime.w;
    c *= 1.0 + uColor.z * (.19*(.43-luma(mean))+.46*luma(change));
    c *= 1.0 + uColor.w * (change - luma(change)) * .43;
    c = (c-.43)*(1.0+.55*uCurve.z)+.43+.15*uCurve.w;
    c *= 1.0+tint(uColor.y,0.0);
    c = mix(vec3(luma(c)), c, 1.0+uColor.x);
    c *= 1.0+.13*uCurve.y;
    vec3 over = max(c-.68, 0.0);
    c -= uCurve.x * over * over / (.26+over);
    c = clamp(c,0.0,1.0);

    vec2 cell = uv*unit*raster;
    vec3 n = random3(cell, uTime.x);
    float y = luma(c);
    if (uGrain.w > .5) {
        // Film granularity peaks in mid densities, with a finer second emulsion layer.
        vec3 fine = random3(cell*1.93, uTime.x*.73);
        float density = .035 + .15*4.0*y*(1.0-y);
        c += uGrain.x*density*(.68*n.r+.41*fine.g+.12*n);
    } else {
        vec3 fixedNoise = random3(cell, uTime.y);
        vec3 chroma = random3(.5*cell, uTime.x*.73);
        float darkness = 1.0-y;
        float gain = .045+.21*darkness*darkness;
        c += gain*(uGrain.x*(n.r+.19*fixedNoise.g)+uGrain.y*.7*(chroma-luma(chroma)));
    }

    float level = clamp(luma(c), 0.0, 1.0);
    c = (c-.45)*(1.0+.63*uGrade.x)+.45;
    c = mix(vec3(luma(c)), c, 1.0+uGrade.y);
    c += tint(uGrade.z,uGrade.w)*(.33+.67*level);
    c += .19*uLight.x + .23*uLight.y*(1.0-level) + .2*uLight.z*level;
    result = vec4(clamp(c,0.0,1.0),1.0);
}
