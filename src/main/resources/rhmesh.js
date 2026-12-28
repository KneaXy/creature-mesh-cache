function initializeCoreMod(){
 var O=Java.type("org.objectweb.asm.Opcodes");
 var V=Java.type("org.objectweb.asm.tree.VarInsnNode");
 var M=Java.type("org.objectweb.asm.tree.MethodInsnNode");
 var API=Java.type("net.minecraftforge.coremod.api.ASMAPI");
 var pkg="com/lycanitesmobs/client/",model=pkg+"obj/ObjModel",state=pkg+"renderer/CustomRenderStates";
 var writer="local/rhmesh/Hook", vb="Lcom/mojang/blaze3d/vertex/IVertexBuilder;", vec="Lnet/minecraft/util/math/vector/";
 var fmt="Lnet/minecraft/client/renderer/vertex/VertexFormat;";
 var rest=vec+"Matrix3f;"+vec+"Matrix4f;IIL"+pkg+"obj/ObjPart;"+vec+"Vector4f;"+vec+"Vector2f;";
 function nextOp(p){do{p=p.getNext();}while(p!==null && p.getOpcode()<0);return p===null?-1:p.getOpcode();}
 function transform(c){
   if(String(c.name)!==model) return c;
   for(var i=0;i<c.methods.size();i++){
    var m=c.methods.get(i);
    if(String(m.name)!=="renderPart" || String(m.desc)!=="("+vb+rest+")V") continue;
    var list=m.instructions, site=null, normal=false, end=false;
    for(var j=0;j<list.size();j++){
      var p=list.get(j), op=p.getOpcode();
      if(op===O.INVOKESTATIC && String(p.owner)===writer)return c;
      if(op===O.PUTFIELD && String(p.name)==="normals") normal=true;
      if(op===O.INVOKEINTERFACE && String(p.name)==="func_181675_d")end=true;
      if(op===O.IFNONNULL && p.getPrevious().getOpcode()===O.ALOAD && p.getPrevious()["var"]===1 && nextOp(p)===O.RETURN && normal){
        if(site!==null)return c;
        site=p;
      }
    }
    if(!site||!end)return c;
    // Feed the existing null guard. The original loop remains the fallback.
    var slots=[0,2,3,4,5,6,7,8];
    for(var k=0;k<slots.length;k++){
     var n=slots[k];
     list.insertBefore(site,new V(n===4||n===5?O.ILOAD:O.ALOAD,n));
    }
    list.insertBefore(site,new M(O.INVOKESTATIC,writer,"emit","("+vb+"L"+model+";"+rest+")"+vb,false));
    m.maxStack=Math.max(m.maxStack,9);
    API.log("INFO","[RHMesh] Lycanites OBJ cache hook ready");
    return c;
   }
   return c;
 }
 function format(c){
   if(String(c.name)!==state)return c;
   for(var i=0;i<c.methods.size();i++){
    var m=c.methods.get(i);
    if(String(m.name)!=="getObjRenderType")continue;
    var list=m.instructions;
    for(var j=0;j<list.size();j++){
     var p=list.get(j);
     if(p.getOpcode()===O.PUTSTATIC && String(p.owner)===state &&
       String(p.name)==="POS_COL_TEX_LIGHT_FADE_NORMAL" && String(p.desc)===fmt &&
       p.getPrevious().getOpcode()===O.INVOKESPECIAL && String(p.getPrevious().name)==="<init>"){
       list.insertBefore(p,new M(O.INVOKESTATIC,writer,"canonical","("+fmt+")"+fmt,false));
       API.log("INFO","[RHMesh] Lycanites vertex format hook ready");
       return c;
     }
    }
   }
   return c;
 }
 var citadel="com/github/alexthe666/citadel/client/model/",gecko="software/bernie/geckolib3/";
 var manager="net/minecraft/client/renderer/entity/EntityRendererManager";
 // Right after a method reads the list of things to draw, let a hook replace that list.
 // No jump is added, and the list has the same type.
 function list(c,method,params,owner,field,type,slots,hook,name,args,label){
   for(var i=0;i<c.methods.size();i++){
    var m=c.methods.get(i);
    if(String(m.name)!==method || String(m.desc)!=="("+params+")V")continue;
    var all=m.instructions,site=null;
    for(var j=0;j<all.size();j++){
      var p=all.get(j);
      if(p.getOpcode()===O.GETFIELD && String(p.owner)===owner && String(p.name)===field && String(p.desc)===type){
        if(site!==null)return c;
        site=p;
      }
    }
    if(site===null)return c;
    var at=site.getNext();
    for(var k=0;k<slots.length;k++)all.insertBefore(at,new V(slots[k],k));
    all.insertBefore(at,new M(O.INVOKESTATIC,hook,name,"("+type+args+params+")"+type,false));
    m.maxStack=Math.max(m.maxStack,slots.length+2);
    API.log("INFO","[RHMesh] "+label+" hook ready");
    return c;
   }
   return c;
 }
 var A=O.ALOAD,N=O.ILOAD,F=O.FLOAD;
 function boxes(c){
   return list(c,"doRender","Lcom/mojang/blaze3d/matrix/MatrixStack$Entry;"+vb+"IIFFFF",citadel+"AdvancedModelBox","field_78804_l",
     "Lit/unimi/dsi/fastutil/objects/ObjectList;",[A,A,A,N,N,F,F,F,F],"local/rhmesh/CitadelHook","boxes","L"+citadel+"AdvancedModelBox;","Citadel");
 }
 function cubes(c){
   return list(c,"renderCube","L"+gecko+"geo/render/built/GeoCube;Lcom/mojang/blaze3d/matrix/MatrixStack;"+vb+"IIFFFF",gecko+"geo/render/built/GeoCube","quads",
     "[L"+gecko+"geo/render/built/GeoQuad;",[A,A,A,A,N,N,F,F,F,F],"local/rhmesh/GeckoHook","quads","L"+gecko+"renderers/geo/IGeoRenderer;","GeckoLib");
 }
 // Tells the filter which entity is being drawn.
 function entities(c){
   for(var i=0;i<c.methods.size();i++){
    var m=c.methods.get(i);
    if(String(m.name)!=="func_229084_a_")continue;
    var all=m.instructions,ends=[];
    for(var j=0;j<all.size();j++)if(all.get(j).getOpcode()===O.RETURN)ends.push(all.get(j));
    for(var k=0;k<ends.length;k++)all.insertBefore(ends[k],new M(O.INVOKESTATIC,"local/rhmesh/Creatures","end","()V",false));
    var first=all.getFirst();
    all.insertBefore(first,new V(O.ALOAD,1));
    all.insertBefore(first,new M(O.INVOKESTATIC,"local/rhmesh/Creatures","begin","(Lnet/minecraft/entity/Entity;)V",false));
    return c;
   }
   return c;
 }
 return {
  "rhmesh_citadel":{"target":{"type":"CLASS","name":(citadel+"AdvancedModelBox").replace(/\//g,".")},"transformer":boxes},
  "rhmesh_geckolib":{"target":{"type":"CLASS","name":(gecko+"renderers/geo/IGeoRenderer").replace(/\//g,".")},"transformer":cubes},
  "rhmesh_entities":{"target":{"type":"CLASS","name":manager.replace(/\//g,".")},"transformer":entities},
  "rhmesh_model":{"target":{"type":"CLASS","name":model.replace(/\//g,".")},"transformer":transform},
  "rhmesh_format":{"target":{"type":"CLASS","name":state.replace(/\//g,".")},"transformer":format}
 };
}

