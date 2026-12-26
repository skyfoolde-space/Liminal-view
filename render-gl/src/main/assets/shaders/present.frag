#version 300 es
precision highp float;
in vec2 vUv;
out vec4 result;
uniform sampler2D uSource;
uniform sampler2D uMark;
uniform vec4 uMarkBox;
uniform float uFlip;

void main() {
    vec2 uv = vec2(vUv.x, mix(vUv.y, 1.0-vUv.y, uFlip));
    vec3 c = texture(uSource, uv).rgb;
    if (uMarkBox.z>0.0) {
        vec2 st = (uv-uMarkBox.xy)/uMarkBox.zw;
        if (all(greaterThanEqual(st,vec2(0))) && all(lessThan(st,vec2(1)))) {
            vec4 mark = textureLod(uMark,vec2(st.x,1.0-st.y),0.0);
            c = mix(c,mark.rgb,mark.a);
        }
    }
    result = vec4(c,1.0);
}
