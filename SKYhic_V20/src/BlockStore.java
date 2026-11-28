import java.util.*;
class BlockStore extends HashMap<SkyBlock.Block,Integer> {
 java.util.function.Predicate<SkyBlock.Block> protectedBlock=b->false;
 final Map<Long,Set<SkyBlock.Block>> chunks=new HashMap<>();
 final Map<SkyBlock.Block,Integer> changes=new HashMap<>();
 static long key(int x,int z){return ((long)x<<32)^(z&0xffffffffL);}
 static long key(SkyBlock.Block b){return key(Math.floorDiv(b.x(),16),Math.floorDiv(b.z(),16));}
 @Override public Integer put(SkyBlock.Block b,Integer v){if(protectedBlock.test(b))return get(b);Integer old=super.put(b,v);if(old==null)chunks.computeIfAbsent(key(b),k->new HashSet<>()).add(b);if(!Objects.equals(old,v))changes.put(b,v);return old;}
 @Override public Integer remove(Object o){if(o instanceof SkyBlock.Block b&&protectedBlock.test(b))return null;Integer old=super.remove(o);if(old!=null&&o instanceof SkyBlock.Block b){var s=chunks.get(key(b));if(s!=null)s.remove(b);changes.put(b,-1);}return old;}
 @Override public void clear(){super.clear();chunks.clear();changes.clear();protectedBlock=b->false;}
 @Override public void putAll(Map<? extends SkyBlock.Block,? extends Integer> m){m.forEach(this::put);}
 Iterable<SkyBlock.Block> nearby(double x,double z,int r){ArrayList<SkyBlock.Block> out=new ArrayList<>();for(int a=Math.floorDiv((int)Math.floor(x)-r,16);a<=Math.floorDiv((int)Math.floor(x)+r,16);a++)for(int c=Math.floorDiv((int)Math.floor(z)-r,16);c<=Math.floorDiv((int)Math.floor(z)+r,16);c++){var s=chunks.get(key(a,c));if(s!=null)out.addAll(s);}return out;}
}
