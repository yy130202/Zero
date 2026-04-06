#version 330

in vec2 texCoord;
out vec2 fragTexCoord;

void main() {
    fragTexCoord = texCoord;
    gl_Position = gl_ProjectionMatrix * gl_ModelViewMatrix * gl_Vertex;
}
