#version 300 es
precision highp float;
in vec2 vUv;
out vec4 result;
uniform sampler2D uSource;
uniform sampler2D uHistory;
uniform sampler2D uMark;
uniform vec2 uSize;
uniform vec4 uTime;
uniform vec4 uSignal;   // luma loss, chroma loss, samples, delay
uniform vec4 uDigital;  // amount, quantization, samples, subsampling
uniform vec2 uField;    // inter-field blend, valid history
uniform vec4 uTape;     // jitter, head switch, dropout event, dropout intensity
uniform vec2 uDamage;   // film wear and block events
uniform vec4 uMarkBox;

float hash(vec2 p) {
    vec3 p3 = fract(vec3(p.xyx)*vec3(.1031,.1030,.0973));
    p3 += dot(p3,p3.yzx+33.33);
    return fract((p3.x+p3.y)*p3.z);
}
float luma(vec3 c) { return dot(c,vec3(.299,.587,.114)); }
vec3 chroma(vec3 c) { return c-vec3(luma(c)); }
vec3 scan(vec2 coord, float old) {
    vec3 current = textureLod(uSource,coord,0.0).rgb;
    return mix(current,textureLod(uHistory,coord,0.0).rgb,old);
}

void main() {
    vec2 unit = uSize/max(uSize.x,uSize.y);
    vec2 grid = unit*max(120.0, uSignal.z);
    vec2 uv = vUv;
    float line = floor(uv.y*grid.y);
    float row = hash(vec2(line,uTime.x*550.0));
    float seconds = uTime.z;
    // The head transition is local to the lower edge. Correlated scan displacement,
    // plus small line noise, avoids moving the entire image like a handheld camera.
    float band = uTape.y*(1.0-smoothstep(.009,.023,uv.y+.003*sin(seconds*7.0)));
    uv.x += (uTape.x*(.86*(row-.5)+1.6*sin(line*.074+seconds*14.0)) +
             band*(6.0+20.0*(row-.5)))/grid.x;
    float old = mod(line,2.0)*uField.x*uField.y;
    vec3 c;
    if (uSignal.x+uSignal.y+uSignal.w > 0.0) {
        vec2 d = vec2(1.0/grid.x,0);
        vec2 yOffset = d*(.55+uSignal.x*1.45);
        vec3 center = scan(uv,old);
        vec3 soft = (scan(uv-yOffset,old)+scan(uv+yOffset,old))*.5;
        float y = luma(mix(center,soft,.62*uSignal.x));
        vec2 colorUv = uv-uSignal.w*d*4.3;
        vec2 tap = d*(.9+4.7*uSignal.y);
        vec3 color = .32*scan(colorUv,old) +
            .23*(scan(colorUv-tap*.45,old)+scan(colorUv+tap*.45,old)) +
            .11*(scan(colorUv-tap,old)+scan(colorUv+tap,old));
        c = y+mix(chroma(scan(colorUv,old)),chroma(color),uSignal.y);
        c += vec3((row-.5)*.026*uSignal.x);
    } else if (uDigital.x > 0.0) {
        vec2 raster = uDigital.z*unit;
        vec2 center = (floor(raster*uv)+.5)/raster;
        vec2 sub = vec2(uDigital.w>.7 ? 4.0:2.0, uDigital.w>.7 ? 1.0:2.0);
        vec2 colorUv = (floor(uv*raster/sub)+.5)*sub/raster;
        vec3 pixels = scan(center,old);
        vec3 signal = luma(pixels)+mix(chroma(pixels),chroma(scan(colorUv,old)),uDigital.w);
        float levels = mix(255.0,22.0,sqrt(uDigital.y));
        c = mix(scan(uv,old), floor(signal*levels+.5)/levels,uDigital.x);
    } else {
        c = scan(uv,old);
    }

    if (uMarkBox.z>0.0) {
        vec2 st = (uv-uMarkBox.xy)/uMarkBox.zw;
        if (all(greaterThanEqual(st,vec2(0))) && all(lessThan(st,vec2(1)))) {
            vec4 title = textureLod(uMark,vec2(st.x,1.0-st.y),0.0);
            c = mix(c,title.rgb,title.a);
        }
    }
    if (uTape.z>0.0) {
        float stripe = hash(vec2(floor(seconds*3.0),uTime.y));
        float edge = 1.0-smoothstep(.001,.014*uTape.w+.003,abs(uv.y-stripe));
        float packet = step(.28,hash(vec2(floor(uv.x*7.0),line)));
        c = mix(c,vec3(.45+.48*row),edge*packet*uTape.z);
    }
    c = mix(c,vec3(row),.46*band);
    if (uDamage.x>0.0) {
        // A short coherent abrasion and isolated specks in film coordinates.
        float scratchX = hash(vec2(uTime.y,floor(seconds*2.0)));
        float scratch = 1.0-smoothstep(.0003,.0017,abs(uv.x-scratchX-.00065*sin(uv.y*24.0)));
        float dust = step(.99945,hash(floor(uv*unit*350.0)+uTime.x));
        c += uDamage.x*(.47*scratch-.73*dust);
    }
    if (uDamage.y>0.0 && uField.y>0.0) {
        vec2 block = floor(uv*uDigital.z*unit/16.0);
        float packet = hash(block+floor(seconds*4.0)+uTime.y);
        if (packet>.92) {
            vec2 from = uv+vec2((packet-.96)*2.0,0.0);
            c = mix(c,textureLod(uHistory,from,0.0).rgb,uDamage.y);
        }
    }
    result = vec4(clamp(c,0.0,1.0),1.0);
}
