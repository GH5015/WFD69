package io.github.some_example_name.database;

import io.github.some_example_name.model.Player;
import io.github.some_example_name.model.Position;
import io.github.some_example_name.model.TechnicalAttributes;
import java.util.*;

/** Classe histórica completa do WFL Draft de 2000. */
public final class DraftClass2000 {
    private DraftClass2000() { }
    public static List<Player> getPlayers() {
        List<Player> p = new ArrayList<>();
        add(p,"Kaká","Brasil","CAM","CF",78,82,36,87,89,92); add(p,"Adriano","Brasil","ST","CF",80,61,29,94,78,88);
        add(p,"Petr Čech","Tchéquia","GK",null,11,43,82,92,18,91); add(p,"Michael Essien","Gana","CM","CDM",58,70,73,91,68,87);
        add(p,"Antonio Cassano","Itália","CF","CAM",75,79,29,77,89,85); add(p,"Pepe Reina","Espanha","GK",null,12,47,77,87,20,87);
        add(p,"Darijo Srna","Croácia","RB","RM",56,71,70,89,73,85); add(p,"Mikel Arteta","Espanha","CM","CAM",58,77,54,75,76,85);
        add(p,"Víctor Valdés","Espanha","GK",null,12,44,76,86,20,87); add(p,"Thiago Motta","Itália","CM","CDM",55,73,68,87,68,87);
        add(p,"Landon Donovan","EUA","CAM","CF",66,67,35,84,74,82); add(p,"Alberto Gilardino","Itália","ST",null,73,55,27,82,67,85);
        add(p,"Philippe Mexès","França","CB",null,37,61,74,85,54,84); add(p,"Alex","Brasil","CB",null,43,61,74,91,56,84);
        add(p,"Naldo","Brasil","CB",null,45,60,74,93,55,85); add(p,"José Bosingwa","Portugal","RB","RWB",51,64,67,87,69,83);
        add(p,"Kim Källström","Suécia","CM","CAM",59,72,53,77,71,82); add(p,"Jermain Defoe","Inglaterra","ST",null,72,52,25,86,72,83);
        add(p,"Rodrigo Palacio","Argentina","ST","RW",70,60,27,86,76,84); add(p,"Joleon Lescott","Inglaterra","CB","LB",37,59,72,88,53,83);
        add(p,"Steven Pienaar","África do Sul","CAM","RM",60,70,42,75,75,81); add(p,"Vincent Enyeama","Nigéria","GK",null,11,40,73,84,18,82);
        add(p,"Fabricio Coloccini","Argentina","CB",null,38,61,70,82,55,82); add(p,"Hélder Postiga","Portugal","ST","CF",66,53,25,76,64,79);
        add(p,"Phil Jagielka","Inglaterra","CB","CDM",39,59,69,85,53,82); add(p,"Simon Rolfes","Alemanha","CM","CDM",52,67,62,80,62,82);
        add(p,"Thomas Hitzlsperger","Alemanha","CM","LM",57,66,54,80,62,81); add(p,"Hamit Altıntop","Turquia","CM","RM",59,68,54,82,68,82);
        add(p,"Andreas Hinkel","Alemanha","RB","RWB",44,58,64,79,59,79); add(p,"Tuncay Şanlı","Turquia","ST","RW",66,58,32,83,69,80);
        add(p,"DaMarcus Beasley","EUA","LW","LM",58,58,36,84,71,76); add(p,"Oguchi Onyewu","EUA","CB",null,32,51,65,86,44,77);
        add(p,"Madjid Bougherra","Argélia","CB","RB",35,54,65,82,50,77); add(p,"Houssine Kharja","Marrocos","CM","CAM",52,63,49,73,63,77);
        add(p,"Mathieu Bodmer","França","CM","CDM",57,69,59,81,66,79); add(p,"Julius Aghahowa","Nigéria","ST","RW",64,49,24,84,67,76);
        add(p,"Marco Amelia","Itália","GK",null,10,37,70,81,17,81); add(p,"Allan McGregor","Escócia","GK",null,10,37,72,85,16,81);
        add(p,"Albert Riera","Espanha","LM","LW",60,66,40,78,72,81); add(p,"Andoni Iraola","Espanha","RB","RM",50,64,66,82,64,82);
        add(p,"Christian Maggio","Itália","RB","RM",56,64,66,88,68,83); add(p,"Aleksandr Kerzhakov","Rússia","ST",null,69,52,25,82,65,81);
        add(p,"Marat Izmailov","Rússia","CAM","RM",58,68,43,74,72,80); add(p,"Vasili Berezutski","Rússia","CB","RB",35,57,67,85,49,80);
        add(p,"Aleksei Berezutski","Rússia","CB","LB",35,57,67,84,49,80); add(p,"Aleksandr Anyukov","Rússia","RB","RWB",47,60,65,83,61,80);
        add(p,"Markus Rosenberg","Suécia","ST","CF",65,53,27,79,65,79); add(p,"Tobias Hysén","Suécia","LW","ST",61,58,33,81,69,77);
        add(p,"John Alvbåge","Suécia","GK",null,9,32,62,73,14,73); add(p,"Per Nilsson","Suécia","CB",null,32,53,64,80,46,77);
        add(p,"Wes Hoolahan","Irlanda","CAM","CM",52,65,34,65,70,76); add(p,"Andy Reid","Irlanda","CAM","LM",54,65,37,70,68,77);
        add(p,"Chris Baird","Irlanda do Norte","RB","CB",38,54,60,75,50,76); add(p,"Rickie Lambert","Inglaterra","ST",null,58,48,24,72,53,80);
        add(p,"Steve Sidwell","Inglaterra","CM","CDM",51,62,57,79,59,78); add(p,"Tal Ben Haim","Israel","CB","RB",34,54,65,84,48,78);
        add(p,"Gary Caldwell","Escócia","CB",null,33,55,64,81,48,77); add(p,"Boaz Myhill","País de Gales","GK",null,10,34,64,78,15,76);
        add(p,"Daniel Braaten","Noruega","RW","ST",60,55,29,83,69,75); add(p,"Yasser Al-Qahtani","Arábia Saudita","ST","CF",63,51,25,75,65,76);
        return p;
    }
    private static void add(List<Player> ps,String n,String nat,String pri,String sec,int a,int pa,int d,int f,int dr,int pot){
        Map<String,Integer> at=new HashMap<>(); at.put("ataque",a);at.put("passe",pa);at.put("defesa",d);at.put("fisico",f);at.put("drible",dr);
        ps.add(new Player(n,nat,Position.valueOf(pri),sec==null?null:Position.valueOf(sec),18,new TechnicalAttributes(at),pot,8_000d+Math.max(0,pot-78)*800d));
    }
}
