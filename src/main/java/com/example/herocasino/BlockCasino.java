package com.example.herocasino;

import java.util.Random;

import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.block.Block;
import net.minecraft.block.BlockContainer;
import net.minecraft.block.material.Material;
import net.minecraft.client.renderer.texture.IIconRegister;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIcon;
import net.minecraft.util.MathHelper;
import net.minecraft.world.World;

public class BlockCasino extends BlockContainer {
    @SideOnly(Side.CLIENT)
    private IIcon front, side, top;

    public BlockCasino() {
        super(Material.iron);
        setBlockName("herocasino.casino");
        setHardness(3.5F);
        setResistance(10.0F);
        setStepSound(soundTypeMetal);
        setLightLevel(0.8F);
        setHarvestLevel("pickaxe", 1);
        setCreativeTab(CreativeTabs.tabRedstone);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new TileEntityCasino();
    }

    // Drawn by RenderCasinoTile (an OBJ model); -1 = no normal block rendering
    @Override
    public int getRenderType() {
        return -1;
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public boolean onBlockActivated(World world, int x, int y, int z, EntityPlayer player, int s, float hx, float hy, float hz) {
        if (!world.isRemote) {
            player.openGui(HeroCasino.instance, 0, world, x, y, z);
        }
        return true;
    }

    @Override
    public void onBlockPlacedBy(World world, int x, int y, int z, EntityLivingBase placer, ItemStack stack) {
        int l = MathHelper.floor_double((double) (placer.rotationYaw * 4.0F / 360.0F) + 0.5D) & 3;
        int meta = l == 0 ? 2 : l == 1 ? 5 : l == 2 ? 3 : 4;
        world.setBlockMetadataWithNotify(x, y, z, meta, 2);
    }

    @Override
    public void breakBlock(World world, int x, int y, int z, Block block, int meta) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof TileEntityCasino && !world.isRemote) {
            TileEntityCasino c = (TileEntityCasino) te;
            Random r = world.rand;
            for (int i = 0; i < c.getSizeInventory(); i++) {
                ItemStack st = c.getStackInSlot(i);
                if (st == null) continue;
                EntityItem e = new EntityItem(world, x + 0.5, y + 0.5, z + 0.5, st.copy());
                e.motionX = r.nextGaussian() * 0.05;
                e.motionY = 0.2;
                e.motionZ = r.nextGaussian() * 0.05;
                world.spawnEntityInWorld(e);
            }
        }
        super.breakBlock(world, x, y, z, block, meta);
    }

    @Override
    @SideOnly(Side.CLIENT)
    public void registerBlockIcons(IIconRegister reg) {
        front = reg.registerIcon(HeroCasino.MODID + ":casino_front");
        side = reg.registerIcon(HeroCasino.MODID + ":casino_side");
        top = reg.registerIcon(HeroCasino.MODID + ":casino_top");
    }

    @Override
    @SideOnly(Side.CLIENT)
    public IIcon getIcon(int s, int meta) {
        if (s == 0 || s == 1) return top;
        if (meta == 0) meta = 3; // inventory / default: front faces south
        return s == meta ? front : side;
    }
}
