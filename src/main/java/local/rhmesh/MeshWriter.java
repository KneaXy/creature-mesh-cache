package local.rhmesh;
import java.nio.*;
import java.util.WeakHashMap;
import com.lycanitesmobs.client.obj.*;
import net.minecraft.client.renderer.BufferBuilder;
import net.minecraft.client.renderer.vertex.*;
import net.minecraft.util.math.vector.*;

final class MeshWriter {
    // All cached values are model-space data. No camera, world, player or texture references.
    private static final WeakHashMap<Mesh, Packed> CACHE=new WeakHashMap<>();
    private static final class Packed {
        final Vertex[] vertices;
        final int[] indices;
        final Vector3f[] normals;
        // One normal per triangle.
        final float[] faces;
        final float[] points;
        final int[] order;
        Packed(ObjModel model,Mesh mesh){
            vertices=mesh.vertices;
            indices=mesh.indices;
            normals=mesh.normals;
            faces=new float[indices.length];
            // One entry per distinct vertex: position then texture coordinates.
            order=indices.clone();
            points=new float[vertices.length*5];
            for(int i=0;i<vertices.length;i++){
                Vertex w=vertices[i];
                if(w==null)continue;
                Vector3f q=w.getPos();Vector2f t=w.getTexCoords();
                points[i*5]=q.func_195899_a();points[i*5+1]=q.func_195900_b();points[i*5+2]=q.func_195902_c();
                points[i*5+3]=t.field_189982_i;points[i*5+4]=t.field_189983_j;
            }
            int k=0;
            for(int i=0;i<indices.length;i+=3){
                Vector3f n=normals[i];
                if(n==null){
                    n=model.getNormal(vertices[indices[i]].getPos(),vertices[indices[i+1]].getPos(),vertices[indices[i+2]].getPos());
                    normals[i]=n;
                }
                faces[k++]=n.func_195899_a();faces[k++]=n.func_195900_b();faces[k++]=n.func_195902_c();
            }
        }
    }
    private static synchronized Packed packed(ObjModel model,ObjPart part,Mesh mesh){
        Packed p=CACHE.get(mesh);
        if(p==null || p.vertices!=mesh.vertices || p.indices!=mesh.indices || p.normals!=mesh.normals){
            p=new Packed(model,mesh);
            check(model,part,p);
            CACHE.put(mesh,p);
        }
        return p;
    }
    // Another class than BufferBuilder: Hook leaves it to the original drawing method.
    private static final class Reference extends BufferBuilder {Reference(int size){super(size);}}
    private static BufferBuilder mine,original;
    // Before a part is used for the first time, draw it both ways, away from the screen, and compare every byte.
    private static void check(ObjModel model,ObjPart part,Packed p){
        if(mine==null){
            mine=new BufferBuilder(65536);original=new Reference(65536);
            mine.func_181668_a(4,DefaultVertexFormats.field_227849_i_);
            original.func_181668_a(4,DefaultVertexFormats.field_227849_i_);
        }
        mine.field_227824_l_=original.field_227824_l_=0;
        mine.field_178997_d=original.field_178997_d=0;
        Matrix4f a=Matrix4f.func_226593_a_(.7f,-1.2f,.9f);
        a.func_226596_a_(new Quaternion(.31f,-.62f,.4f,false));
        a.func_226595_a_(Matrix4f.func_226599_b_(-1.5f,.6f,3.8f));
        Matrix3f n=new Matrix3f(a);
        Vector4f color=new Vector4f(.3f,.6f,.9f,.7f);
        Vector2f scroll=new Vector2f(3.5f,17.25f);
        int light=0x00B00050,fade=3;
        if(!direct(mine,p,n,a,light,fade,color,scroll))return;
        model.renderPart(original,n,a,light,fade,part,color,scroll);
        int bytes=mine.field_227824_l_;
        boolean same=bytes==original.field_227824_l_ && mine.field_178997_d==original.field_178997_d;
        for(int i=0;same && i<bytes;i++)same=mine.field_179001_a.get(i)==original.field_179001_a.get(i);
        if(!same)throw new IllegalStateException("Different result for "+model.filename+", part "+part.getName());
    }
    private static final boolean LITTLE=ByteOrder.nativeOrder()==ByteOrder.LITTLE_ENDIAN;
    private static final class Scratch {int[] points=new int[4096],out=new int[16384];}
    private static final ThreadLocal<Scratch> SCRATCH=ThreadLocal.withInitial(Scratch::new);
    private static VertexFormat known;
    // One log line per case, to know in a real game which way creatures are drawn.
    private static boolean toldDirect,toldOriginal;
    private static void tell(boolean ok,BufferBuilder b){
        if(ok)toldDirect=true;else toldOriginal=true;
        Hook.LOG.info(ok?"Direct creature drawing is active":"Unusual buffer, drawn by Lycanites Mobs as usual: "+b.field_179011_q);
    }
    // Compared once per format object: position, color, texture, overlay, light, normal, padding.
    private static boolean entityLayout(VertexFormat f){
        if(f==null)return false;
        if(f==DefaultVertexFormats.field_227849_i_ || f==known)return true;
        if(!f.func_227894_c_().equals(DefaultVertexFormats.field_227849_i_.func_227894_c_()))return false;
        known=f;
        return true;
    }
    private static int pack(float v){return ((byte)(int)(v*255f))&255;}
    private static int norm(float v){return ((int)((v<-1f?-1f:v>1f?1f:v)*127f))&255;}
    // Writes whole vertices straight into the builder's own memory. False when anything is unusual.
    private static boolean direct(BufferBuilder b,Packed m,Matrix3f n,Matrix4f a,int light,int fade,Vector4f color,Vector2f scroll){
        boolean ok=LITTLE && b.field_179010_r && !b.field_227854_a_ && b.field_181678_g==0 && entityLayout(b.field_179011_q);
        if(ok?!toldDirect:!toldOriginal)tell(ok,b);
        if(!ok)return false;
        int corners=m.order.length;
        if(corners==0)return true;
        int bytes=corners*36;
        Scratch s=SCRATCH.get();
        int[] pt=s.points,out=s.out;
        float[] src=m.points;
        if(pt.length<src.length)s.points=pt=new int[src.length*3/2];
        if(out.length<corners*9)s.out=out=new int[corners*27/2+9];
        float a00=a.field_226575_a_,a01=a.field_226576_b_,a02=a.field_226577_c_,a03=a.field_226578_d_;
        float a10=a.field_226579_e_,a11=a.field_226580_f_,a12=a.field_226581_g_,a13=a.field_226582_h_;
        float a20=a.field_226583_i_,a21=a.field_226584_j_,a22=a.field_226585_k_,a23=a.field_226586_l_;
        float u=scroll.field_189982_i*0.01f,v=scroll.field_189983_j*0.01f;
        for(int i=0;i<src.length;i+=5){
            float x=src[i],y=src[i+1],z=src[i+2];
            pt[i]=Float.floatToRawIntBits(a00*x+a01*y+a02*z+a03);
            pt[i+1]=Float.floatToRawIntBits(a10*x+a11*y+a12*z+a13);
            pt[i+2]=Float.floatToRawIntBits(a20*x+a21*y+a22*z+a23);
            pt[i+3]=Float.floatToRawIntBits(src[i+3]+u);
            pt[i+4]=Float.floatToRawIntBits(1f-(src[i+4]+v));
        }
        float n00=n.field_226097_a_,n01=n.field_226098_b_,n02=n.field_226099_c_;
        float n10=n.field_226100_d_,n11=n.field_226101_e_,n12=n.field_226102_f_;
        float n20=n.field_226103_g_,n21=n.field_226104_h_,n22=n.field_226105_i_;
        int rgba=pack(color.func_195910_a())|pack(color.func_195913_b())<<8|pack(color.func_195914_c())<<16|pack(color.func_195915_d())<<24;
        int overlay=(10-fade)<<16;
        float[] d=m.faces;int[] order=m.order;
        for(int i=0,k=0,o=0;i<corners;k+=3){
            float x=d[k],y=d[k+1],z=d[k+2];
            int packed=norm(n00*x+n01*y+n02*z)|norm(n10*x+n11*y+n12*z)<<8|norm(n20*x+n21*y+n22*z)<<16;
            for(int e=i+3;i<e;i++,o+=9){
                int p=order[i]*5;
                out[o]=pt[p];out[o+1]=pt[p+1];out[o+2]=pt[p+2];
                out[o+3]=rgba;
                out[o+4]=pt[p+3];out[o+5]=pt[p+4];
                out[o+6]=overlay;out[o+7]=light;out[o+8]=packed;
            }
        }
        // Same spare room as Minecraft keeps: one more vertex.
        b.func_181670_b(bytes+36);
        ByteBuffer target=b.field_179001_a;
        int before=target.position();
        ((Buffer)target).position(b.field_227824_l_);
        target.asIntBuffer().put(out,0,corners*9);
        ((Buffer)target).position(before);
        b.field_227824_l_+=bytes;
        b.field_178997_d+=corners;
        return true;
    }
    // True when the part has been written. False leaves it to the original drawing method.
    static boolean emit(BufferBuilder b,ObjModel model,Matrix3f nmat,Matrix4f mat,int light,int fade,ObjPart part,Vector4f color,Vector2f scroll){
        Mesh mesh=part.mesh;
        if(mesh==null || mesh.indices==null || mesh.vertices==null || mesh.normals==null ||
           mesh.indices.length%3!=0 || mesh.indices.length>300000 || mesh.normals.length<mesh.indices.length)return false;
        return direct(b,packed(model,part,mesh),nmat,mat,light,fade,color,scroll);
    }
}
