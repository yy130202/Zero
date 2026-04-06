#version 330

uniform sampler2D screenTexture;
uniform vec2 resolution;
uniform int passType;
uniform float time;
uniform vec4 rect;
uniform float radius;
uniform int isDarkBg;

in vec2 fragTexCoord;
out vec4 fragColor;

void main() {
    vec2 uv = fragTexCoord;
    
    if (passType == 0) {
        vec2 pixel = 1.0 / resolution;
        vec4 sum = vec4(0.0);
        sum += texture(screenTexture, uv) * 0.2270270270;
        sum += texture(screenTexture, uv + vec2(pixel.x * 1.411764706, 0.0)) * 0.3162162162;
        sum += texture(screenTexture, uv - vec2(pixel.x * 1.411764706, 0.0)) * 0.3162162162;
        sum += texture(screenTexture, uv + vec2(pixel.x * 3.294117647, 0.0)) * 0.0702702703;
        sum += texture(screenTexture, uv - vec2(pixel.x * 3.294117647, 0.0)) * 0.0702702703;
        fragColor = sum;
    } else if (passType == 1) {
        vec2 pixel = 1.0 / resolution;
        vec4 sum = vec4(0.0);
        sum += texture(screenTexture, uv) * 0.2270270270;
        sum += texture(screenTexture, uv + vec2(0.0, pixel.y * 1.411764706)) * 0.3162162162;
        sum += texture(screenTexture, uv - vec2(0.0, pixel.y * 1.411764706)) * 0.3162162162;
        sum += texture(screenTexture, uv + vec2(0.0, pixel.y * 3.294117647)) * 0.0702702703;
        sum += texture(screenTexture, uv - vec2(0.0, pixel.y * 3.294117647)) * 0.0702702703;
        fragColor = sum;
    } else if (passType == 2) {
        vec2 fragCoord = uv * resolution;
        vec2 center = rect.xy + rect.zw * 0.5;
        vec2 halfSize = rect.zw * 0.5;
        vec2 d = abs(fragCoord - center) - halfSize + vec2(radius);
        float dist = length(max(d, 0.0)) - radius;
        
        if (dist > 0.0) {
            discard;
        }
        
        vec4 bg = texture(screenTexture, uv);
        float blurAmount = 0.002;
        vec4 sum = vec4(0.0);
        sum += texture(screenTexture, uv);
        sum += texture(screenTexture, uv + vec2(blurAmount, 0.0));
        sum += texture(screenTexture, uv - vec2(blurAmount, 0.0));
        sum += texture(screenTexture, uv + vec2(0.0, blurAmount));
        sum += texture(screenTexture, uv - vec2(0.0, blurAmount));
        bg = sum / 5.0;
        
        if (isDarkBg == 1) {
            fragColor = vec4(bg.rgb * 0.3, 0.85);
        } else {
            fragColor = vec4(bg.rgb * 0.5, 0.7);
        }
    } else {
        fragColor = texture(screenTexture, uv);
    }
}
