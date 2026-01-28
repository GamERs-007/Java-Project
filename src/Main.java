import java.util.ArrayList;
import java.util.Scanner;
import java.util.*;
import java.text.DecimalFormat;
import java.awt.*;
import java.awt.event.*;

public class Main
{
    public static void main(String[] args)
    {
        System.out.println();
        System.out.println(
                        "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                        "█░▄▄▀█▀▄▄▀█░▄▀▄░█░▄▄▀██░▄▄▀█░▄▄▀█▄░▄██░▄▄░█░▄▄▀█░▄▀▄░█░▄▄█\n" +
                        "█░▄▄▀█░██░█░█▄█░█░▄▄▀██░████░▀▀░██░███░█▀▀█░▀▀░█░█▄█░█░▄▄█\n" +
                        "█░▀▀░██▄▄██▄███▄█▄▄▄▄██░▀▀▄█▄██▄██▄███░▀▀▄█▄██▄█▄███▄█▄▄▄█\n" +
                        "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
        System.out.println("-----------------Welcome to BombCatGame!!-----------------");
        System.out.println("-This is a Bomb disarming mini-game, the game has 4 cards-");
        System.out.println("  [BombCat]: Better drop it, otherwise it will kill you!");
        System.out.println("      [Kit]: For defusing BombCat.");
        System.out.println("     [Skip]: Skip this round to the next player.");
        System.out.println("  [Predict]: To Predict what the next card is.");
        System.out.println("-------------Type 'BombCat' to Start The Game-------------");
        Scanner Scan1 = new Scanner(System.in);
        String check = Scan1.nextLine();
        if (check.equals("BombCat"))
        {
            gameStart();
        }
        while (!check.equals("BombCat"))
        {
            System.out.println("----------------Wrong Passwords! Try Again----------------");
            check = Scan1.nextLine();
            if (check.equals("BombCat"))
            {
                gameStart();
            }
        }
    }

    public static void gameStart()
    {
        for (int i = 0; i < 50; i++)
        {
            System.out.println();
        }
        System.out.print(
                        "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                        "█░▄▄░█░▄▄▀██░▄▀▄░██░▄▄▄████░▄▄▄░█▄▄░▄▄█░▄▄▀██░▄▄▀█▄▄░▄▄█░█\n" +
                        "█░█▀▀█░▀▀░██░█░█░██░▄▄▄████▄▄▄▀▀███░███░▀▀░██░▀▀▄███░███░█\n" +
                        "█░▀▀▄█░██░██░███░██░▀▀▀████░▀▀▀░███░███░██░██░██░███░███▀█\n" +
                        "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
        int playerHP = 1;
        int computerHP = 1;
        ArrayList<Integer> player = new ArrayList<Integer>(Arrays.asList(1));
        ArrayList<Integer> computer = new ArrayList<Integer>(Arrays.asList(1));
        ArrayList<Integer> cards = new ArrayList<Integer>(Arrays.asList(1, 1, 1, 1, 1, 2, 2, 2, 2, 2, 3, 3, 3, 3, 3, 3, 3, 3, 0, 0, 0, 0, 0, 0, 0, 2, 3, 1)); //0 = BombCat, 1 = Kit, 2 = Skip, 3 = Predict
        cards = shuffleCards(cards);
        playerRound(cards, player, computer, playerHP, computerHP);
    }

    public static void playerRound(ArrayList<Integer> cards, ArrayList<Integer> player, ArrayList<Integer> computer, int playerHP, int computerHP)
    {
        if (computerHP == 1 && playerHP == 1)
        {
            gameUpdate(cards, player, computer, playerHP, computerHP);
            Scanner Scan2 = new Scanner(System.in);
            String choice = Scan2.nextLine();
            if (choice.equals("1"))
            {
                skip("player", cards, player, computer, playerHP, computerHP);
            }
            if (choice.equals("2"))
            {
                predict("player", cards, player, computer, playerHP, computerHP);
            }
            if (choice.equals("3"))
            {
                dealCards(cards,player);
                if (player.get(player.size()-1) == 0)
                {
                    for (int i = 0; i < 50; i++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                 Player gets a [BombCat]!!");
                }
                else if (player.get(player.size()-1) == 1)
                {
                    for (int i = 0; i < 50; i++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                          You gets a [Kit]");
                }
                else if (player.get(player.size()-1) == 2)
                {
                    for (int i = 0; i < 50; i++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                         You gets a [Skip]");
                }
                else if (player.get(player.size()-1) == 3)
                {
                    for (int i = 0; i < 50; i++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                      You gets a [Predict]");
                }
                if (checkBomb(player))
                {
                    kit(player,"player");
                }
                if (cards.size() <= 0)
                {
                    System.out.println();
                    System.out.println(
                                    "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                                    "██░▄▄▀█░▄▄▀█░▄▄▀█░███░█░█░▄▄▀█░▄▄█░▄▄█▄░▄█░▄▄▀█░▄▄▀█▄░▄█░█\n" +
                                    "██░██░█░▀▀▄█░▀▀░█▄▀░▀▄█▄█░▀▀▄█░▄▄█▄▄▀██░██░▀▀░█░▀▀▄██░██▄█\n" +
                                    "██░▀▀░█▄█▄▄█▄██▄██▄█▄██▀█▄█▄▄█▄▄▄█▄▄▄██▄██▄██▄█▄█▄▄██▄██▀█\n" +
                                    "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
                    System.out.println();
                    restart();
                }
                computerRound(cards, player, computer, playerHP, computerHP);
            }
            else {
                for (int i = 0; i < 50; i++)
                {
                    System.out.println();
                }
                System.out.println("------------Press → {1} {2} {3} to use the cards------------");
                playerRound(cards, player, computer, playerHP, computerHP);
            }
        }
    }

    public static void computerRound(ArrayList<Integer> cards, ArrayList<Integer> player, ArrayList<Integer> computer, int playerHP, int computerHP)
    {
        System.out.println("Computer Round...");
        int Skip = 0;
        int Predict = 0;
        for (Integer integer : computer)
        {
            if (integer == 2)
            {
                Skip++;
            }
            else if (integer == 3)
            {
                Predict++;
            }
        }
        if (Predict > 0)
        {
            predict("computer", cards, player, computer, playerHP, computerHP);
        }
        else if (Skip > 0)
        {
            int ran = (int)(Math.random()*11);
            if (ran > 5)
            {
                skip("computer", cards, player, computer, playerHP, computerHP);
            }
            else
            {
                dealCards(cards, computer);
                System.out.println("Computer taking cards...");
                if (computer.get(computer.size()-1) == 0)
                {
                    System.out.println("Computer gets a [BombCat]!!");
                    kit(computer,"computer");
                }
                System.out.println("Computer Round Finished...");
                if (cards.size() == 0)
                {
                    System.out.println();
                    System.out.println(
                                    "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                                    "██░▄▄▀█░▄▄▀█░▄▄▀█░███░█░█░▄▄▀█░▄▄█░▄▄█▄░▄█░▄▄▀█░▄▄▀█▄░▄█░█\n" +
                                    "██░██░█░▀▀▄█░▀▀░█▄▀░▀▄█▄█░▀▀▄█░▄▄█▄▄▀██░██░▀▀░█░▀▀▄██░██▄█\n" +
                                    "██░▀▀░█▄█▄▄█▄██▄██▄█▄██▀█▄█▄▄█▄▄▄█▄▄▄██▄██▄██▄█▄█▄▄██▄██▀█\n" +
                                    "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
                    System.out.println();
                    restart();
                }
                playerRound(cards, player, computer, playerHP, computerHP);
            }
        }
        else
        {
            dealCards(cards, computer);
            System.out.println("Computer taking cards...");
            if (computer.get(computer.size()-1) == 0)
            {
                System.out.println("Computer gets a [BombCat]!!");
                kit(computer,"computer");
            }
            System.out.println("Computer Round Finished...");
            if (cards.size() == 0)
            {
                System.out.println();
                System.out.println(
                                "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                                "██░▄▄▀█░▄▄▀█░▄▄▀█░███░█░█░▄▄▀█░▄▄█░▄▄█▄░▄█░▄▄▀█░▄▄▀█▄░▄█░█\n" +
                                "██░██░█░▀▀▄█░▀▀░█▄▀░▀▄█▄█░▀▀▄█░▄▄█▄▄▀██░██░▀▀░█░▀▀▄██░██▄█\n" +
                                "██░▀▀░█▄█▄▄█▄██▄██▄█▄██▀█▄█▄▄█▄▄▄█▄▄▄██▄██▄██▄█▄█▄▄██▄██▀█\n" +
                                "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
                System.out.println();
                restart();
            }
            playerRound(cards, player, computer, playerHP, computerHP);
        }
    }

    public static ArrayList<Integer> shuffleCards(ArrayList<Integer> cards)
    {
        ArrayList<Integer> shuffledCards = new ArrayList<Integer>();
        int numCards = cards.size();
        for (int i = 0; i < numCards; i++)
        {
            Random rand = new Random();
            int randomPosition = rand.nextInt(cards.size());
            shuffledCards.add(cards.get(randomPosition));
            cards.remove(randomPosition);
        }
        shuffledCards.add(0, (int)(Math.random()+1)*2);
        return shuffledCards;
    }

    public static void dealCards(ArrayList<Integer> cards, ArrayList<Integer> person)
    {
        if (cards.size() > 0)
        {
            person.add(cards.get(0));
            cards.remove(0);
        }
    }


    public static Boolean checkBomb(ArrayList<Integer> person)
    {
        for (Integer per : person)
        {
            if (per == 0)
            {
                return true;
            }
        }
        return false;
    }

    public static void kit(ArrayList<Integer> person, String Person)
    {
        for (int i = 0; i < person.size(); i++)
        {
            if (Person.equals("player"))
            {
                if (person.get(i) == 1)
                {
                    person.remove(i);
                    System.out.println("                                       Player used a [Kit]");
                    System.out.println("                                  Player Defused [BombCat]");
                    person.remove(person.size()-1);
                    break;
                }
            }
            else if (Person.equals("computer"))
            {
                if (person.get(i) == 1)
                {
                    person.remove(i);
                    System.out.println("Computer used a [Kit]");
                    System.out.println("Computer Defused [BombCat]");
                    person.remove(person.size()-1);
                    break;
                }
            }
        }
        if (checkBomb(person))
        {
            if (Person.equals("player"))
            {
                System.out.println("---------------Sorry~~ you don't have [Kit]---------------");
                System.out.println("+++++++++++++++++++++++++BOOM!!+++++++++++++++++++++++++++");
                drawBomb();
                System.out.println("**********************************************************");
                System.out.println("++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
                System.out.println("----------------------------------------------------------");
                System.out.println("=====================COMPUTER WINS!=======================");
                System.out.println("----------------------------------------------------------");
                System.out.println("++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
                System.out.println("**********************************************************");
                System.out.println();
                restart();
            }
            else if (Person.equals("computer"))
            {
                System.out.println("---------------Oh!computer don't have [Kit]---------------");
                System.out.println("+++++++++++++++++++++++++BOOM!!+++++++++++++++++++++++++++");
                System.out.println(
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠋⠻⣿⣿⣿⣿⣿⣿⣿⣿⡿⣿⣷⣿⢿⣿⣿⣿⣿⣿⢿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣿⣧⠀⠀⠈⠻⣿⣿⣿⣿⣿⣿⣷⣶⣶⣶⣾⣿⣿⣿⠛⠃⠀⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣿⠉⠀⠀⠀⢀⠜⢻⣿⣿⣿⣿⣿⣿⣿⣿⣿⡿⢋⠀⠀⠀⠀⢫⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣿⠤⠆⠀⠀⠀⠐⠦⡘⠉⠋⠁⠀⠈⠙⠉⢉⡴⠁⠀⠀⠀⠀⠸⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⡿⡀⠀⠴⣤⢔⣔⠇⠀⠀⠉⠈⡐⠃⠉⠁⠈⠀⢲⠀⠀⠀⠀⢠⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣯⡁⠐⠗⢈⣁⣁⠀⠀⣀⠈⢈⡏⡉⡀⠀⠀⠀⠀⠁⠀⠀⠀⠘⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣟⢡⣾⣿⣿⠿⠿⢿⣷⣦⡀⠊⠀⠀⠀⣠⣶⣾⣿⣷⣶⣢⣄⠌⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⡿⢟⣿⣏⢁⣴⣶⣮⣤⡉⣿⣿⣤⠤⣴⣿⡟⣫⣵⣶⣍⠙⣿⣧⢫⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣷⡼⣿⢇⣿⣿⣿⣿⣿⣷⢸⣿⡿⠈⢋⣿⢱⣿⣿⣿⣿⣧⣀⢿⣶⣾⣼⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⠁⠘⡏⠉⠉⠉⠉⠉⠉⠉⢉⢿⠇⠀⠘⣍⡈⠉⠙⠛⠛⠉⠙⠉⣹⠉⠹⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⡿⠀⣀⠈⠛⠖⠤⠀⠀⠀⠴⠊⢡⣆⡀⣐⡌⠣⠂⢀⣀⣀⠀⠡⠚⠁⠤⠤⣙⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣷⠀⡀⡀⡀⡀⠀⠀⠀⠀⠀⠀⠀⠉⢳⠁⠀⠀⠀⠀⠀⢀⣀⠀⠀⠒⠐⠄⡼⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣇⠀⠀⠀⠀⠀⣀⠀⠀⠀⠀⠀⣠⠞⠓⢦⡀⠀⠀⠀⠀⠀⠀⠈⠢⡀⠀⣠⣾⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣷⢤⠂⠉⠠⠀⠀⠀⠀⠀⠈⠀⠀⠀⠀⠁⠀⠀⠀⠀⠑⠂⡄⠀⢑⣼⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⣿⠍⠀⠂⢀⣜⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⡀⢠⣴⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⣿⡟⠀⢀⡴⠋⠘⢿⣻⣿⣷⣦⣤⣤⣤⣤⣤⡶⠒⠂⠀⠀⠀⠹⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⡟⠀⠀⠈⠀⠀⠐⠀⢹⣿⡟⣅⣥⠑⠟⣻⡟⠁⠀⠀⠀⠀⠀⠀⠹⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⣿⣿⠁⠀⠀⠀⠀⠀⠀⠀⠀⢁⠙⡤⣗⣵⠋⡷⠁⠀⠀⠈⠀⠀⠀⠀⠀⢹⣿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⣿⡿⠃⠀⠀⢀⠀⠀⠀⠀⠀⠀⠀⠱⣿⣿⠉⡽⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢿⣿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⡟⠁⠀⠀⠀⠀⠐⠀⠀⠀⠀⠀⠀⠁⠽⡿⠚⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠙⢿⣿⣿⣿⣿⣿⣿⣿\n" +
                                "⣿⣿⣿⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⢿⣿⣿⣿⣿⣿⣿⣿⣿");
                System.out.println(
                                "▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄▄\n" +
                                "███████████░███░█▄░▄██░▀██░██░▀██░██░▄▄▄██░▄▄▀█░██████████\n" +
                                "███████████░█░█░██░███░█░█░██░█░█░██░▄▄▄██░▀▀▄█░██████████\n" +
                                "███████████▄▀▄▀▄█▀░▀██░██▄░██░██▄░██░▀▀▀██░██░█▀██████████\n" +
                                "▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀▀\n");
                System.out.println("**********************************************************");
                System.out.println("++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
                System.out.println("----------------------------------------------------------");
                System.out.println("=======================PLAYER WINS!=======================");
                System.out.println("----------------------------------------------------------");
                System.out.println("++++++++++++++++++++++++++++++++++++++++++++++++++++++++++");
                System.out.println("**********************************************************");
                System.out.println();
                restart();
            }
        }
    }

    public static void skip(String who, ArrayList<Integer> cards, ArrayList<Integer> player, ArrayList<Integer> computer, int playerHP, int computerHP)
    {
        if (who.equals("player"))
        {
            for (int i = 0; i < player.size(); i++)
            {
                if (player.get(i) == 2)
                {
                    player.remove(i);
                    for (int j = 0; j < 50; j++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                      Player used a [Skip]");
                    computerRound(cards, player, computer, playerHP, computerHP);
                    break;
                }
            }
            for (int k = 0; k < 50; k++)
            {
                System.out.println();
            }
            System.out.println("No [Skip] Cards!");
            playerRound(cards, player, computer, playerHP, computerHP);
        }
        else if (who.equals("computer"))
        {
            for (int i = 0; i < computer.size(); i++)
            {
                if (computer.get(i) == 2)
                {
                    computer.remove(i);
                    System.out.println("Computer used a [Skip]");
                    System.out.println("Computer Round Finished...");
                    playerRound(cards, player, computer, playerHP, computerHP);
                    break;
                }
            }
        }
    }

    public static void predict(String person, ArrayList<Integer> cards, ArrayList<Integer> player, ArrayList<Integer> computer, int playerHP, int computerHP)
    {
        if (person.equals("player"))
        {
            for (int i = 0; i < player.size(); i++)
            {
                if (player.get(i) == 3)
                {
                    player.remove(i);
                    for (int j = 0; j < 50; j++)
                    {
                        System.out.println();
                    }
                    System.out.println("                                   Player used a [Predict]");
                    if (cards.get(0) == 0)
                    {
                        System.out.println("                               The Next Cards is [BombCat]");
                    }
                    if (cards.get(0) == 1)
                    {
                        System.out.println("                                   The Next Cards is [Kit]");
                    }
                    if (cards.get(0) == 2)
                    {
                        System.out.println("                                  The Next Cards is [Skip]");
                    }
                    if (cards.get(0) == 3)
                    {
                        System.out.println("                               The Next Cards is [Predict]");
                    }
                    playerRound(cards, player, computer, playerHP, computerHP);
                    break;
                }
            }
            for (int k = 0; k < 50; k++)
            {
                System.out.println();
            }
            System.out.println("No [Predict] Cards!");
            playerRound(cards, player, computer, playerHP, computerHP);
        }
        if (person.equals("computer"))
        {
            int Skip = 0;
            for (Integer integer : computer)
            {
                if (integer == 2)
                {
                    Skip++;
                }
            }
            for (int i = 0; i < computer.size(); i++)
            {
                if (computer.get(i) == 3)
                {
                    computer.remove(i);
                    System.out.println("Computer used a [Predict]");
                    if (cards.get(0) != 0)
                    {
                        dealCards(cards, computer);
                        System.out.println("Computer taking cards...");
                        System.out.println("Computer Round Finished...");
                        playerRound(cards, player, computer, playerHP, computerHP);
                    }
                    else if (Skip > 0)
                    {
                        skip("computer", cards, player, computer, playerHP, computerHP);
                    }
                    else
                    {
                        System.out.println("Computer taking cards...");
                        dealCards(cards, computer);
                        if (checkBomb(computer))
                        {
                            System.out.println("Computer gets a [BombCat]!!");
                            kit(computer, "computer");
                        }
                        System.out.println("Computer Round Finished...");
                        playerRound(cards, player, computer, playerHP, computerHP);
                    }
                }
            }

        }
    }


    public static void restart()
    {
        Scanner Scan3 = new Scanner(System.in);
        System.out.println("---------------Type 'restart' to Try Again!---------------");
        String check = Scan3.nextLine();
        if (check.equals("restart"))
        {
            gameStart();
        }
        while (!check.equals("restart"))
        {
            System.out.println("----------------Wrong Passwords! Try Again----------------");
            check = Scan3.nextLine();
            if (check.equals("restart"))
            {
                gameStart();
            }
        }
    }

    public static void drawBomb()
    {
        System.out.println();
        System.out.println(
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣀⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠘⣿⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣤⣄⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠹⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣰⣿⡿⠋⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢠⣦⣄⠀⠀⠀⠀⠀⠙⠂⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣾⠟⠋⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠉⠻⢷⣄⠀⠀⠀⠀⡀⠀⠀⠀⠀⠀⡀⠀⠀⠀⠻⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠉⠁⠀⠀⢸⣷⣄⡀⠀⣠⣾⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣾⠏⠙⠛⢛⠋⠹⣷⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣀⣀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠰⢷⣶⣾⠟⠋⠀⠀⠀⠀⠀⠀⠘⣿⣀⠀⠀⠀⠀⠀⠲⠿⠿⠿⠿⠿⠃\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⢻⣧⣤⡶⣤⣄⡀⠀⠀⠀⢈⣿⡿⠿⠆⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣠⡾⣿⠉⢸⡆⠀⢿⡇⠀⠀⢠⡿⠁⠀⠀⠀⠀⠀⠦⣤⣤⣀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣠⣿⠁⠹⣆⢸⣧⣶⡛⠁⠀⠀⣿⡇⠀⠀⠀⠀⠀⠀⠀⠀⠉⠛⠃⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢰⣶⣶⣿⠙⣧⠀⣿⠿⠁⠉⢻⣶⡿⠿⠿⡷⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⢀⣿⣌⠿⣿⣿⣧⣼⣿⣿⣦⡀⠀⠀⠋⠀⠀⠀⠀⠀⠘⣦⡀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⣀⣀⣀⣀⣼⣿⠛⣿⣾⣿⣿⣿⣿⣿⣿⠇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠘⢿⣦⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⢀⣠⣴⣾⣿⣿⣿⣿⣿⣿⣇⣴⣿⣿⣿⣿⣿⣿⣿⡿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⠉⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⣠⣾⣿⣿⠟⠋⠉⠀⠀⣸⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣧⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⣠⣾⣿⡿⠋⠀⢀⣤⣴⣶⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣷⣄⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⢀⣾⣿⣿⠋⢀⣴⣾⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣦⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⢀⣾⣿⡿⠁⣰⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣧⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⣾⣿⣿⠃⣼⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⢸⣿⣿⡏⣼⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⣾⣿⣿⣧⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⡇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⢹⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠘⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⢹⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠇⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⢻⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠏⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠹⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⡿⠋⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠈⠻⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠟⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠈⠻⢿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⣿⠿⠋⠁⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀\n" +
                        "⠀⠀⠀⠀⠀⠀⠀⠀⠀⠈⠙⠛⠿⢿⣿⣿⣿⣿⣿⣿⣿⠿⠿⠛⠉⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀⠀");
    }

    public static void gameUpdate(ArrayList<Integer> cards, ArrayList<Integer> player, ArrayList<Integer> computer, int playerHP, int computerHP)
    {
        int NumBombCat = 0;
        int Kit = 0;
        int Skip = 0;
        int Predict = 0;
        for (Integer card : cards)
        {
            if (card == 0)
            {
                NumBombCat++;
            }
        }
        for (Integer integer : player)
        {
            if (integer == 1)
            {
                Kit++;
            }
            else if (integer == 2)
            {
                Skip++;
            }
            else if (integer == 3)
            {
                Predict++;
            }
        }
        double percentageBombCat = ((double)NumBombCat/(double)cards.size())* 100;
        String  str = String.format("%.2f",percentageBombCat);
        double roundPercentageBombCat = Double.parseDouble(str);
        System.out.println();
        System.out.println("|>======================================================<|");
        System.out.println("|>    <COMPUTER STATUS>                                 <|");
        System.out.println("|>    * NumCards: " + computer.size() + "                                     <|");
        System.out.println("|>======================================================<|");
        System.out.println("                  << BombCat%: " + roundPercentageBombCat + "%" + " >>");
        System.out.println("                  << CardsRemains: " + cards.size() + " >>");
        System.out.println("|>======================================================<|");
        System.out.println("|>                                   * NumCards: " + player.size() + "      <|");
        System.out.println("|>                                   <PLAYER STATUS>    <|");
        System.out.println("|>======================================================<|");
        System.out.println("                      Press → {1} {2} {3} to use the cards");
        System.out.println();
        System.out.println("                                                    Kit: " + Kit);
        System.out.println("                                          {1}      Skip: " + Skip );
        System.out.println("                                          {2}   Predict: " + Predict);
        System.out.println("                                          {3} TakeCards: " + "∞");
        System.out.println("* Player Round...");
        System.out.print("* >>");

//
//        Cheat code
//        System.out.println();
//        System.out.println("<CHEAT MODE>");
//        System.out.println("   Cards: " + cards);
//        System.out.println("  Player: " + player);
//        System.out.println("Computer: " + computer);
//        System.out.println("0 = BombCat, 1 = Kit, 2 = Skip, 3 = Predict");
    }
}


