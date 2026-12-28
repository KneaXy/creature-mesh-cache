import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.jar.JarFile;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.FieldVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * Build tool only, not included in the mod.
 * Writes copies of a few game and mod classes with public members, so javac accepts what the access transformer opens in game.
 * Usage: OpenAccess <output folder> <game jar> <class name>...
 */
public class OpenAccess {
    static int open(int access) {
        return (access & ~(Opcodes.ACC_PRIVATE | Opcodes.ACC_PROTECTED)) | Opcodes.ACC_PUBLIC;
    }

    public static void main(String[] args) throws Exception {
        try (JarFile jar = new JarFile(args[1])) {
            for (int i = 2; i < args.length; i++) {
                ClassWriter writer = new ClassWriter(0);
                try (InputStream in = jar.getInputStream(jar.getJarEntry(args[i] + ".class"))) {
                    new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9, writer) {
                        @Override
                        public void visit(int version, int access, String name, String sig, String parent, String[] interfaces) {
                            super.visit(version, open(access), name, sig, parent, interfaces);
                        }

                        @Override
                        public void visitInnerClass(String name, String outer, String inner, int access) {
                            super.visitInnerClass(name, outer, inner, open(access));
                        }

                        @Override
                        public FieldVisitor visitField(int access, String name, String desc, String sig, Object value) {
                            return super.visitField(open(access), name, desc, sig, value);
                        }

                        @Override
                        public MethodVisitor visitMethod(int access, String name, String desc, String sig, String[] ex) {
                            return super.visitMethod(name.equals("func_181670_b") ? open(access) : access, name, desc, sig, ex);
                        }
                    }, 0);
                }
                Path target = Paths.get(args[0], args[i] + ".class");
                Files.createDirectories(target.getParent());
                Files.write(target, writer.toByteArray());
            }
        }
    }
}
